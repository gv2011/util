package com.github.gv2011.util.gpath.imp;

import com.github.gv2011.util.gpath.GPath;
import com.github.gv2011.util.icol.Opt;

import oshi.hardware.HWPartition;


final class PartitionPath extends AbstractGPath{

  private final DiskPath diskPath;

  PartitionPath(final DiskPath diskPath, final String partitionUuid) {
    super(partitionUuid);
    this.diskPath = diskPath;
  }

  @Override
  public Opt<java.nio.file.Path> asFilePath() {
    return partition().map(p->java.nio.file.Path.of(p.getMountPoint()));
  }

  @Override
  public Opt<GPath> parent() {
    return Opt.of(diskPath);
  }

  @Override
  public GPath resolve(final String element) {
    return new DefaultGPath(this, element);
  }

  Opt<HWPartition> partition(){
    return diskPath.getPartition(name());
  }

  @Override
  public boolean isAvailable() {
    return partition().isPresent();
  }



}
