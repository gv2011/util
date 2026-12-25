package com.github.gv2011.http.imp.server;

import static com.github.gv2011.util.CollectionUtils.toSingle;
import static com.github.gv2011.util.Verify.verify;
import static com.github.gv2011.util.Verify.verifyEqual;
import static com.github.gv2011.util.bytes.ByteUtils.copyFromStream;
import static com.github.gv2011.util.bytes.DataTypes.APPLICATION_OCTET_STREAM;
import static com.github.gv2011.util.ex.Exceptions.call;
import static com.github.gv2011.util.ex.Exceptions.callWithCloseable;
import static com.github.gv2011.util.ex.Exceptions.format;
import static com.github.gv2011.util.icol.ICollections.listFrom;
import static com.github.gv2011.util.icol.ICollections.sortedMapFrom;
import static com.github.gv2011.util.icol.ICollections.toIList;
import static com.github.gv2011.util.icol.ICollections.toISortedMap;
import static java.util.function.Predicate.not;
import static java.util.stream.Collectors.flatMapping;
import static java.util.stream.Collectors.groupingBy;
import static org.eclipse.jetty.http.HttpHeader.CONTENT_TYPE;
import static org.eclipse.jetty.http.HttpHeader.HOST;
import static org.slf4j.LoggerFactory.getLogger;

import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.List;

import javax.net.ssl.ExtendedSSLSession;
import javax.net.ssl.SNIHostName;
import javax.net.ssl.SNIServerName;
import javax.net.ssl.SSLPeerUnverifiedException;

import org.eclipse.jetty.http.HttpField;
import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.util.HostPort;
import org.slf4j.Logger;

import com.github.gv2011.http.imp.HttpFactoryImp;
import com.github.gv2011.util.BeanUtils;
import com.github.gv2011.util.bytes.Bytes;
import com.github.gv2011.util.bytes.DataType;
import com.github.gv2011.util.bytes.TypedBytes;
import com.github.gv2011.util.http.Method;
import com.github.gv2011.util.http.Request;
import com.github.gv2011.util.icol.IList;
import com.github.gv2011.util.icol.ISortedMap;
import com.github.gv2011.util.icol.Opt;
import com.github.gv2011.util.icol.Path;
import com.github.gv2011.util.sec.CertificateChain;
import com.github.gv2011.util.sec.Domain;
import com.github.gv2011.util.sec.SecUtils;
import com.github.gv2011.util.tstr.TypedString;

final class JettyRequestConverter {

  private static final Logger LOG = getLogger(JettyRequestConverter.class);

  private final HttpFactoryImp http;

  JettyRequestConverter(final HttpFactoryImp http) {
    this.http = http;
  }


  final Request convert(final org.eclipse.jetty.server.Request request) {

    final ISortedMap<String, IList<String>> headers = getHeaders(request);

    final Domain host = Opt.of(getHost(headers))
      .filter(not(Domain::isInetAddress))
      .orElse(Domain.LOCALHOST)
    ;

    final boolean secure = request.isSecure();
    final Opt<CertificateChain> peerCertificateChain;
    if(secure){
      final ExtendedSSLSession session =
        Opt.ofNullable(request.getAttribute("org.eclipse.jetty.servlet.request.ssl_session"))
        .tryCast(ExtendedSSLSession.class)
        .get()
      ;
      checkSelectedServerCertificate(host, session);
      peerCertificateChain = getPeerCertificateChain(session);
      final Opt<Domain> sniHost = getSniHost(session);
      sniHost.ifPresentDo(sni->verifyEqual(host, sni));
      verifyEqual(Domain.from(session.getLocalPrincipal()), host);
    }
    else{
      peerCertificateChain = Opt.empty();
    }

    final Method method = TypedString.create(Method.class, request.getMethod());

    final Path path = http.decodePath(request.getHttpURI().getPath());

    final ISortedMap<String, IList<String>> parameters = getParameters(request);

    final Opt<TypedBytes> entity;
    {
      final Opt<Long> length = Opt.of(request.getLength()).filter(l->l.longValue()!=-1);
      final Opt<Bytes> bytes = Opt.of(readContent(request, length)).filter(not(Bytes::isEmpty));
      entity = bytes.map(b->b.typed(getDataType(headers)));
    }

    return BeanUtils.beanBuilder(Request.class)
      .set(Request::from).to(request.getConnectionMetaData().getRemoteSocketAddress())
      .set(Request::host).to(host)
      .set(Request::secure).to(secure)
      .set(Request::peerCertificateChain).to(peerCertificateChain)
      .set(Request::method).to(method)
      .set(Request::path).to(path)
      .set(Request::headers).to(headers)
      .set(Request::parameters).to(parameters)
      .set(Request::entity).to(entity)
      .build()
    ;
  }

  private static final ISortedMap<String, IList<String>> getHeaders(
    final org.eclipse.jetty.server.Request jettyRequest
  ) {
    return sortedMapFrom(
      jettyRequest.getHeaders().stream()
      .collect(groupingBy(
        HttpField::getName,
        flatMapping(f->f.getValueList().stream(), toIList()))
      )
    );
  }

  private static String getHeaderValue(
    final ISortedMap<String, IList<String>> headers, final HttpHeader header
  ){
    return headers.get(header.lowerCaseName()).single();
  }


  private static Domain getHost(final ISortedMap<String, IList<String>> headers){
    return Domain.parse(
      new HostPort(
        verify(
          getHeaderValue(headers, HOST),
          h->!h.contains("%"),
          h->format("Host header is percent-encoded (unsupported): {}", h)
        )
      )
      .getHost()
    );
  }

  private static ISortedMap<String, IList<String>> getParameters(final org.eclipse.jetty.server.Request jettyRequest){
    return
      call(()->org.eclipse.jetty.server.Request.getParameters(jettyRequest)).stream()
      .collect(toISortedMap(
        f->f.getName(),
        f->listFrom(f.getValues())
      ))
    ;
  }

  private static Bytes readContent(final org.eclipse.jetty.server.Request jettyRequest, final Opt<Long> length){
    return callWithCloseable(
      ()->org.eclipse.jetty.server.Request.asInputStream(jettyRequest),
      s->{
        return length
          .map(l->copyFromStream(s, l))
          .orElseGet(()->copyFromStream(()->s))
        ;
      }
    );
  }

  private static DataType getDataType(final ISortedMap<String, IList<String>> headers){
    return tryGetHeaderValue(headers, CONTENT_TYPE)
      .map(t->DataType.parse(t))
      .orElse(APPLICATION_OCTET_STREAM)
    ;
  }

  private static Opt<String> tryGetHeaderValue(
    final ISortedMap<String, IList<String>> headers, final HttpHeader header
  ){
    return headers.get(header.lowerCaseName()).asOpt();
  }


  private void checkSelectedServerCertificate(final Domain host, final ExtendedSSLSession session) {
    verifyEqual(Domain.from(((X509Certificate)session.getLocalCertificates()[0]).getSubjectX500Principal()), host);
  }

  private Opt<CertificateChain> getPeerCertificateChain(final ExtendedSSLSession session) {
    try{
      final IList<X509Certificate> certs = Arrays.stream(session.getPeerCertificates()).map(c->(X509Certificate)c).collect(toIList());
      return certs.isEmpty() ? Opt.empty() : Opt.of(SecUtils.createCertificateChain(certs));
    }
    catch (final SSLPeerUnverifiedException e) {
      return Opt.empty();
    }
    catch(final RuntimeException e){
      LOG.error("Could not obtain peer certificate chain.", e);
      return Opt.empty();
    }
  }

  private Opt<Domain> getSniHost(final ExtendedSSLSession session) {
    final List<SNIServerName> sniNames = session.getRequestedServerNames();
    try{
      return Opt.of(sniNames.stream()
        .filter(sni->sni instanceof SNIHostName)
        .map(sni->{
          verifyEqual(sni.getType(), 0);
          return Domain.parse(((SNIHostName)sni).getAsciiName());
        })
        .collect(toSingle()))
      ;
      }
    catch(final RuntimeException e){
      LOG.error(format("Could not obtain sni name from {}.", sniNames), e);
      return Opt.empty();
    }
  }


}
