package com.github.gv2011.util.icol;

import static com.github.gv2011.util.Verify.verify;
import static com.github.gv2011.util.icol.ICollections.toIList;
import static com.github.gv2011.util.icol.ICollections.toISortedMap;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.util.Map.Entry;
import java.util.Random;

import org.junit.jupiter.api.Test;

class ISortedMapTest {

  @Test
  void testEntrySet() {
    final IList<String> randomInts = new Random().ints().boxed().distinct().map(i->i.toString()).limit(100).collect(toIList());
    final IList<String> sorted = randomInts.stream().sorted().toList();
    verify(!randomInts.equals(sorted));

    final ISortedMap<String, String> map = randomInts.stream().collect(toISortedMap(i->i, _->""));
    assertThat(map.entrySet().stream().map(Entry::getKey).toList(), is(sorted));
  }

}
