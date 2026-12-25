package com.github.gv2011.util.gpath.imp;

import static com.github.gv2011.util.ex.Exceptions.call;
import static com.github.gv2011.util.icol.ICollections.iCollections;
import static com.github.gv2011.util.icol.ICollections.xStream;

import java.io.IOException;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.NotDirectoryException;
import java.util.stream.Stream;

import com.github.gv2011.util.UrlEncoding;
import com.github.gv2011.util.XStream;
import com.github.gv2011.util.ex.Exceptions;
import com.github.gv2011.util.gpath.GPath;
import com.github.gv2011.util.icol.Opt;
import com.github.gv2011.util.icol.Path;
import com.github.gv2011.util.tstr.AbstractTypedString;

abstract class AbstractGPath extends AbstractTypedString<GPath> implements GPath{

  private final String name;

  protected AbstractGPath(final String name) {
    this.name = name;
  }

  @Override
  public GPath self() {return this;}

  @Override
  public Class<GPath> clazz() {return GPath.class;}


  @Override
  public final String name() {
    return name;
  }

  @Override
  public Opt<java.nio.file.Path> asFilePath() {
    return Opt.empty();
  }

  @Override
  public final Path asPath() {
    return parent().map(p->p.asPath()).orElseGet(iCollections()::emptyPath).addElement(name());
  }

  @Override
  public final String toString() {
    return parent().map(p->p.toString()+"/").orElse("") + UrlEncoding.encodePathElement(name());
  }

  @Override
  public XStream<? extends AbstractGPath> list() {
    return asFilePath().stream().flatMap(filePath->{
      final FileStore fileStore = call(()->Files.getFileStore(filePath));

      final Stream<java.nio.file.Path> children;
      try{children = Files.list(filePath);}
      catch(final NotDirectoryException ex){ return XStream.empty(); }
      catch(final IOException ex){
        if(!Files.isDirectory(filePath)) return XStream.empty();
        else throw Exceptions.wrap(ex);
      }
      return xStream(children)
        .filter(p->call(()->Files.getFileStore(p)).equals(fileStore))
        .map(p->new DefaultGPath(this, p.getFileName().toString()))
      ;
    });
  }

}
