package com.github.gv2011.http.imp.server;

import static com.github.gv2011.util.CollectionUtils.pair;
import static com.github.gv2011.util.CollectionUtils.tryGet;
import static com.github.gv2011.util.ex.Exceptions.call;
import static com.github.gv2011.util.ex.Exceptions.callWithCloseable;
import static com.github.gv2011.util.ex.Exceptions.format;
import static com.github.gv2011.util.icol.ICollections.pathFrom;
import static java.util.Comparator.comparing;
import static java.util.stream.Collectors.joining;
import static org.slf4j.LoggerFactory.getLogger;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.http.HttpStatus;
import org.eclipse.jetty.io.Content;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.util.Callback;
import org.eclipse.jetty.util.URIUtil;
import org.slf4j.Logger;

import com.github.gv2011.http.imp.HttpFactoryImp;
import com.github.gv2011.util.AutoCloseableNt;
import com.github.gv2011.util.BeanUtils;
import com.github.gv2011.util.Pair;
import com.github.gv2011.util.bytes.DataType;
import com.github.gv2011.util.bytes.TypedBytes;
import com.github.gv2011.util.http.Request;
import com.github.gv2011.util.http.RequestHandler;
import com.github.gv2011.util.http.Response;
import com.github.gv2011.util.http.Space;
import com.github.gv2011.util.icol.IList;
import com.github.gv2011.util.icol.Opt;
import com.github.gv2011.util.icol.Path;
import com.github.gv2011.util.sec.Domain;

final class Dispatcher extends Handler.Abstract {

  private static final Logger LOG = getLogger(Dispatcher.class);

  private static interface Finish{
    void done();
    void redirect(String url);
    void notFound(Opt<String> message);
  }


  private final HttpFactoryImp http;
  private final IList<Pair<Space,RequestHandler>> handlers;

  private final Map<Domain,Pair<Path,TypedBytes>> activeTokens = new ConcurrentHashMap<>();

  private final Predicate<Domain> isHttpsHost;

  private final Consumer<Domain> httpsActivator;
  private final JettyRequestConverter requestConverter;

  Dispatcher(
    final HttpFactoryImp http,
    final Predicate<Domain> isHttpsHost,
    final IList<Pair<Space,RequestHandler>> handlers,
    final Consumer<Domain> httpsActivator
  ){
    this.http = http;
    this.isHttpsHost = isHttpsHost;
    this.handlers = handlers;
    this.httpsActivator = httpsActivator;
    this.requestConverter = new JettyRequestConverter(http);
  }

  @Override
  public boolean isRunning() {
    return true;
  }

  @Override
  public boolean handle(
    final org.eclipse.jetty.server.Request jettyRequest,
    final org.eclipse.jetty.server.Response response,
    final Callback callback
  ) throws Exception {
    final Finish finish = new Finish(){
      @Override
      public void done() {callback.succeeded();}
      @Override
      public void redirect(final String url) {
        org.eclipse.jetty.server.Response.sendRedirect(
          jettyRequest, response, callback, HttpStatus.MOVED_PERMANENTLY_301, url, false
        );
      }
      @Override
      public void notFound(final Opt<String> message) {
        org.eclipse.jetty.server.Response.writeError(
          jettyRequest, response, callback, HttpStatus.NOT_FOUND_404, message.orNull()
        );
      }
    };
    tryConvert(jettyRequest).ifPresentDoOrElse(
      r->{
        handle(r, jettyRequest.getHttpURI().getQuery(), response, finish);
      },
      ()->{
        finish.notFound(Opt.empty());
      }
    );
    return true;
  }


  private void handle(
    final Request request,
    final String query,
    final org.eclipse.jetty.server.Response jettyResponse,
    final Finish finish
  ) throws Exception {

    try{

      final Opt<TypedBytes> token = getMatchingToken(request);

      final Opt<Pair<Space, RequestHandler>> optSpaceAndHandler;

      final Opt<Response> response;

      final Opt<String> redirectUrl;

      if(token.isPresent()){
        //Token response
        optSpaceAndHandler = Opt.empty();
        redirectUrl = Opt.empty();
        response = token.map(http::createResponse);
      }
      else{
        final Opt<Domain> redirectHost = getRedirectTargetHost(request);
        if(redirectHost.isPresent()){
          //Redirect to https
          if(!request.secure()){ //Ensure domain is activated if request is plain.
            httpsActivator.accept(redirectHost.get());
          }
          redirectUrl = Opt.of(URIUtil.newURI(
            "https",
            redirectHost.get().toAscii(),
            443,
            request.path().urlEncoded(),
            query
          ));
          optSpaceAndHandler = Opt.empty();
          response = Opt.empty();
        }
        else{
          //Regular response
          redirectUrl = Opt.empty();
          optSpaceAndHandler = selectHandler(request);
          response = optSpaceAndHandler
            .map(spaceAndHandler->{
              final RequestHandler hndlr = spaceAndHandler.getValue();
              return hndlr.handle(removePathPrefix(request, pathFrom(spaceAndHandler.getKey().path())));
            })
          ;
        }
      }

      //Log request:
      if(LOG.isInfoEnabled())LOG.info(
        Stream.<Opt<String>>of(
          Opt.of((request.secure() ? "host: " : "host (plain): ")+request.host()),
          Opt.of("path: "+request.path()),
          request.parameters().isEmpty() ? Opt.empty() : Opt.of("params: "+request.parameters()),
          token.map(t->"token: "+t),
          redirectUrl.map(r->"redirect: "+r),
          optSpaceAndHandler.map(sh->"space: "+sh.getKey()),
          optSpaceAndHandler.map(sh->"handler: "+sh.getValue()),
          response.map(r->"status: "+r.statusCode().code()),
          response.flatMap(Response::entity).map(e->"entity: "+e.content().longSize()+" bytes; "+e.dataType())
        )
        .filter(Opt::isPresent)
        .map(o->o.get().toString())
        .collect(joining(" | "))
      );

      response
        .ifPresentDo(r->{
          write(r, jettyResponse);
          finish.done();
        }).orElseDo(()->{
          redirectUrl
          .ifPresentDo(finish::redirect)
          .orElseDo(()->finish.notFound(Opt.empty()));
        })
      ;

    } catch(final Throwable t){
      final UUID id = UUID.randomUUID();
      LOG.error(format("Handling error {}. Request: {}"), id, errorInfo(request), t);
      finish.notFound(Opt.of(id.toString()));
    }
  }

  private Opt<Domain> getRedirectTargetHost(final Request request) {
    final Domain host = request.host();
    final Domain stripped = stripWww(host);
    if(!isHttpsHost.test(stripped)) return Opt.empty();
    else{
      if(request.secure()){
        return isWww(host) ? Opt.of(stripped) : Opt.empty();
      }
      else{
        return Opt.of(stripped);
      }
    }
  }

  private String errorInfo(final Request r) {
    return
      "From "+r.from() + " | "+
      (r.secure() ? "host: " : "host (plain): ")+r.host() + " | "+
      "path: "+r.path() + " | "+
      "params: "+r.parameters()
    ;
  }

  private String errorInfo(final org.eclipse.jetty.server.Request r) {
    return
      "From "+r.getConnectionMetaData().getRemoteSocketAddress() + " | "+
      (r.isSecure() ? "host: " : "host (plain): ")+r.getHeaders().get(HttpHeader.HOST) + " | "+
      "path: "+r.getHttpURI().getPath() + " | "+
      "params: "+call(()->org.eclipse.jetty.server.Request.getParameters(r))
    ;
  }

  private Domain stripWww(final Domain domain) {
    final Path path = domain.asPath();
    return path.first().equals("www") ? Domain.parse(path.tail()) : domain;
  }

  private boolean isWww(final Domain domain) {
    return domain.asPath().first().equals("www") ;
  }

  private Opt<TypedBytes> getMatchingToken(final Request request) {
    final Opt<TypedBytes> token =
      tryGet(activeTokens, request.host())
      .flatMap(activeToken->
        request.path().equals(activeToken.getKey())
        ? Opt.of(activeToken.getValue())
        : Opt.empty()
      )
    ;
    return token;
  }

  private Request removePathPrefix(final Request req, final Path prefix) {
    return BeanUtils.beanBuilder(Request.class)
      .setAll(req)
      .set(Request::path).to(http.getPath(req).removePrefix(prefix))
      .build()
    ;
  }

  private Opt<Request> tryConvert(final org.eclipse.jetty.server.Request jettyRequest) {
    try{
      return Opt.of(requestConverter.convert(jettyRequest));
    }
    catch(final RuntimeException e){
      LOG.error(format("Could not convert request {}.", errorInfo(jettyRequest)), e);
      return Opt.empty();
    }
  }

  private void write(final Response handlerResponse, final org.eclipse.jetty.server.Response httpResponse) {
    httpResponse.setStatus(handlerResponse.statusCode().code());
    handlerResponse.entity().ifPresentDo(e->{
      final DataType dataType = e.dataType();
      final long length = e.content().longSize();
      httpResponse.getHeaders()
        .put(HttpHeader.CONTENT_TYPE, dataType.toString())
        .put(HttpHeader.CONTENT_LENGTH, length)
      ;
      callWithCloseable(
        ()->Content.Sink.asOutputStream(httpResponse),
        out->{e.content().write(out);}
      );
      LOG.debug("Entity sent: {} bytes, type: {}.", length, dataType);
    });
  }


  private Opt<Pair<Space,RequestHandler>> selectHandler(final Request request) {
    return handlers.stream()
      .filter(e->pathMatches(request, e.getKey()))
      .sorted(
         comparing((final Pair<Space,RequestHandler> p)->p.getKey().path().size())
         .reversed()
      )
      .filter(e->e.getValue().accepts(request))
      .tryFindFirst()
    ;
  }

  private boolean pathMatches(final Request request, final Space space){
    boolean matches = true;
    if(space.host().isPresent()){
      if(!request.host().equals(space.host().get())) matches = false;
    }
    if(matches){
      if(!pathFrom(request.path()).startsWith(pathFrom(space.path()))) matches = false;
    }
    return matches;
  }

  final AutoCloseableNt activate(final Domain host, final Path tokenPath, final TypedBytes token) {
    activeTokens.put(host, pair(tokenPath, token));
    return ()->activeTokens.remove(host);
  }

}
