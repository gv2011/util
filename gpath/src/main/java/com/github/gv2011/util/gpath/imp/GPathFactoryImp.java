package com.github.gv2011.util.gpath.imp;

import static com.github.gv2011.util.CollectionUtils.toOpt;
import static com.github.gv2011.util.CollectionUtils.toSingle;
import static com.github.gv2011.util.Verify.notNull;
import static com.github.gv2011.util.ex.Exceptions.call;

import java.nio.file.FileStore;
import java.nio.file.Files;

import com.github.gv2011.util.UrlEncoding;
import com.github.gv2011.util.XStream;
import com.github.gv2011.util.gpath.GPath;
import com.github.gv2011.util.gpath.GPathFactory;
import com.github.gv2011.util.icol.Opt;
import com.github.gv2011.util.icol.Path;

import oshi.ffm.SystemInfo;
import oshi.hardware.HWDiskStore;
import oshi.hardware.HardwareAbstractionLayer;

public final class GPathFactoryImp implements GPathFactory{

  private final HardwareAbstractionLayer hal = new SystemInfo().getHardware();

  private final RootGPath root = new RootGPath();

  @Override
  public GPath gPathRoot() {
    return root;
  }

  @Override
  public GPath gPath(final Path filePath) {
    // TODO Auto-generated method stub
    return null;
  }

  @Override
  public GPath gPath(final java.nio.file.Path filePath) {
    final PartitionPath partition = getPartition(call(()->Files.getFileStore(filePath)));
    final java.nio.file.Path mountPoint = partition.asFilePath().get();
    return getPath(partition, mountPoint, filePath);
  }

  private GPath getPath(final PartitionPath partition, final java.nio.file.Path mountPoint, final java.nio.file.Path filePath) {
    if(call(()->Files.isSameFile(filePath, mountPoint))) return partition;
    else return
      getPath(partition, mountPoint, notNull(filePath.getParent()))
      .resolve(UrlEncoding.decode(filePath.getFileName().toString()))
    ;
  }

  private PartitionPath getPartition(final FileStore fileStore){
    return root.list().flatMap(disk->disk.list())
      .filter(partition->call(()->Files.getFileStore(partition.asFilePath().get())).equals(fileStore))
      .collect(toSingle())
    ;
  }


  final class RootGPath extends AbstractGPath{

    private RootGPath() {
      super("");
    }

    @Override
    public Opt<GPath> parent() {
      return Opt.empty();
    }

    @Override
    public XStream<DiskPath> list() {
      return XStream.xStream(hal.getDiskStores().stream()).map(ds->new DiskPath(this, ds.getSerial()));
    }

    @Override
    public GPath resolve(final String element) {
      return new DiskPath(this, element);
    }

    Opt<HWDiskStore> getDisk(final String serial) {
      return hal.getDiskStores().stream().filter(d->d.getSerial().equals(serial)).collect(toOpt());
    }

    @Override
    public boolean isAvailable() {
      return true;
    }

  }
}
