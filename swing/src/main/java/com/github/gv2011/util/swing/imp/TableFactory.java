package com.github.gv2011.util.swing.imp;

import java.awt.Dimension;
import java.util.function.Function;

import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.TableModel;

import com.github.gv2011.util.swing.imp.alt.AltTable;

public class TableFactory<E> {

  private final Function<E,TableModel> modelFactory;
  @SuppressWarnings("unused") //TODO
  private final SizeStore sizeStore;

  public TableFactory(final SizeStore sizeStore, final Function<E, TableModel> modelFactory) {
    this.sizeStore = sizeStore;
    this.modelFactory = modelFactory;
  }

  public JScrollPane createTableView(final E obj) {
    final TableModel model = modelFactory.apply(obj);
    final AltTable table = new AltTable("table",model);
    table.setMinimumSize(new Dimension(model.getColumnCount()*15, 15));
    //table.setFillsViewportHeight(true);
    table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
    //sizeStore.registerSizes(table);
    final JScrollPane scrollPane = new JScrollPane(table);
    scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
    scrollPane.getViewport().addChangeListener(_->table.viewPortChanged(scrollPane.getViewport()));
    return scrollPane;
  }


}
