package com.github.gv2011.util.gpath.imp;

import static com.github.gv2011.util.CollectionUtils.toOpt;

import com.github.gv2011.util.XStream;
import com.github.gv2011.util.gpath.GPath;
import com.github.gv2011.util.gpath.imp.GPathFactoryImp.RootGPath;
import com.github.gv2011.util.icol.Opt;

import oshi.hardware.HWPartition;

final class DiskPath extends AbstractGPath{

  private final RootGPath root;

  DiskPath(final RootGPath root, final String name) {
    super(name);
    this.root = root;
  }

  @Override
  public Opt<GPath> parent() {
    return Opt.of(root);
  }


  @Override
  public XStream<PartitionPath> list() {
    return root.getDisk(name()).stream().flatMap(d->d.getPartitions().stream()).map(p->resolve(p.getUuid()));
  }

  @Override
  public PartitionPath resolve(final String element) {
    return new PartitionPath(this, element);
  }

  public Opt<HWPartition> getPartition(final String partitionUuid) {
    return root.getDisk(name()).stream().flatMap(d->d.getPartitions().stream())
      .filter(p->p.getUuid().equals(partitionUuid))
      .collect(toOpt())
    ;
  }

  @Override
  public boolean isAvailable() {
    return root.getDisk(name()).isPresent();
  }

}
