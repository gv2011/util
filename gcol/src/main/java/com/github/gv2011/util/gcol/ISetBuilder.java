package com.github.gv2011.util.gcol;


import com.github.gv2011.util.icol.ISet;
import com.github.gv2011.util.icol.ISet.Builder;
import com.google.common.collect.ImmutableSet;

final class ISetBuilder<E> extends AbstractISetBuilder<ISet<E>,E,ISet.Builder<E>> implements ISet.Builder<E>{

  @Override
  protected Builder<E> self() {
    return this;
  }

  @Override
  public ISet<E> build() {
    synchronized(set){
      return new ISetWrapper<>(ImmutableSet.copyOf(set));
    }
  }

}
