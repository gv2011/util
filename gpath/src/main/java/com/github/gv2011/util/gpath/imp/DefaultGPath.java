package com.github.gv2011.util.gpath.imp;

import java.nio.file.Files;

import com.github.gv2011.util.gpath.GPath;
import com.github.gv2011.util.icol.Opt;

final class DefaultGPath extends AbstractGPath{

  private final AbstractGPath parent;

  DefaultGPath(final AbstractGPath parent, final String name) {
    super(name);
    this.parent = parent;
  }


  @Override
  public Opt<GPath> parent() {
    return Opt.of(parent);
  }


  @Override
  public DefaultGPath resolve(final String element) {
    return new DefaultGPath(this, element);
  }

  @Override
  public boolean isAvailable() {
    return asFilePath().map(filePath->Files.exists(filePath)).orElse(false);
  }


}
