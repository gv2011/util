package com.github.gv2011.util.csv;

import static com.github.gv2011.util.Verify.verifyEqual;

import org.apache.commons.csv.CSVRecord;

import com.github.gv2011.util.icol.AbstractISortedMap;
import com.github.gv2011.util.icol.ISortedMap;
import com.github.gv2011.util.icol.ISortedSet;
import com.github.gv2011.util.icol.Opt;

final class RecordMap extends AbstractISortedMap<String,String>{

  private final ISortedMap<String,Integer> headerMap;
  private final String[] values;

  RecordMap(ISortedMap<String,Integer> headerMap, CSVRecord record) {
    this.headerMap = headerMap;
    values = record.values();
    verifyEqual(values.length, headerMap.size());
  }

  @Override
  public ISortedSet<String> keySet() {
    return headerMap.keySet();
  }

  @Override
  public Opt<String> tryGet(Object key) {
    return headerMap.tryGet(key).map(i->values[i]);
  }

}
