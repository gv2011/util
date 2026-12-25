package com.github.gv2011.util.num;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.stream.Stream;

import org.erdtman.jcs.JsonCanonicalizer;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class DecimalTest {

  static Stream<Arguments> params() {
    return Stream.of(
      arguments("0", "0"),
      arguments("1", "1"),
      arguments("0.0000001", "1e-7"),
      arguments("-0.000001", "-0.000001"),
      arguments("0.0000012345", "0.0000012345"),
      arguments("100000000000000000000", "100000000000000000000"),
      arguments("1000000000000000000000", "1e+21"),
      arguments("1000000000000000000001e-10", "100000000000.0000000001"),
      arguments("12e-8", "1.2e-7"),
      arguments("-123e-9", "-1.23e-7")
    );
  }

  @ParameterizedTest
  @MethodSource("params")
  //TODO: Encode big numbers to String, adapt toEcmaString to be consistent with RFC 8785.
  void testToEcmaString(final String input, final String expected) throws IOException {
    final String ecmaString = NumUtils.parse(input).toEcmaString();
    assertThat(ecmaString, is(expected));

    final BigDecimal dec = new BigDecimal(input).stripTrailingZeros();
    if(dec.precision()<=15 && Math.abs(dec.scale())<=307){
      assertThat(new JsonCanonicalizer("{\"n\":"+input+"}").getEncodedString(), is("{\"n\":"+expected+"}"));
    } else {
      //JSON Parser may round the value.
    }
  }

}
