module com.github.gv2011.jacksonadapter{
  requires transitive tools.jackson.databind;
  requires transitive com.github.gv2011.util.json.imp;

  requires org.slf4j;
  requires tools.jackson.core;
  requires com.github.gv2011.util.beans.imp;
  requires com.github.gv2011.util;

  provides tools.jackson.databind.JacksonModule with com.github.gv2011.jacksonadapter.ImmutableBeansModule;
  provides com.github.gv2011.util.json.Adapter with com.github.gv2011.jacksonadapter.JacksonAdapter;

  /** For tests only **/
  exports com.github.gv2011.jacksonadapter to com.github.gv2011.util.beans.imp;

}