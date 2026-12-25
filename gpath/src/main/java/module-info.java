module com.github.gv2011.util.gpath.imp{
  requires transitive com.github.gv2011.util;

  requires com.github.oshi.common;
  requires com.github.oshi.ffm;

  uses com.github.gv2011.util.gpath.GPathFactory;

  exports com.github.gv2011.util.gpath.imp to com.github.gv2011.util;

  provides com.github.gv2011.util.gpath.GPathFactory with com.github.gv2011.util.gpath.imp.GPathFactoryImp;
}