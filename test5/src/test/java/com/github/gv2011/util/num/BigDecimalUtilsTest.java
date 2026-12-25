package com.github.gv2011.util.num;

import static com.github.gv2011.util.num.BigDecimalUtils.toEngineering;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;


class BigDecimalUtilsTest {

  static final Stream<Arguments> params(){
    return Stream.of(
      arguments(      "0"    ,       0L,  0,   "0"        ),
      arguments(      "1"    ,       1L,  0,   "1"        ),
      arguments(     "10"    ,      10L,  0,   "10"       ),
      arguments(    "100"    ,     100L,  0,  "100"       ),
      arguments(   "1000"    ,       1L, -3,    "1E+3"    ),
      arguments("1000000"    ,       1L, -6,    "1E+6"    ),
      arguments("1002000"    ,    1002L, -3,    "1.002E+6"),
      arguments(      "0.1"  ,     100L,  3,    "0.100"   ),
      arguments(      "0.01" ,      10L,  3,    "0.010"   ),
      arguments(      "0.001",       1L,  3,    "0.001"   ),
      arguments(      "1.2"  ,    1200L,  3,    "1.200"   ),
      arguments(   "1000.2"  , 1000200L,  3, "1000.200"   )
    );
  }


  @ParameterizedTest
  @MethodSource("params")
  public void testToEngineering(final String dec, final long mantissa, final int exponent, final String out) {
    final BigDecimal eng = toEngineering(new BigDecimal(dec));
    assertThat(eng, is(new BigDecimal(BigInteger.valueOf(mantissa), exponent)));
    assertThat(eng.toString(), is(out));
  }

}
