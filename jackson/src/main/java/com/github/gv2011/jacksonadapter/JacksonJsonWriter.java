package com.github.gv2011.jacksonadapter;


import static com.github.gv2011.util.ex.Exceptions.call;


import com.github.gv2011.util.ex.ThrowingRunnable;
import com.github.gv2011.util.json.JsonWriter;
import com.github.gv2011.util.num.Decimal;

import tools.jackson.core.JsonGenerator;

final class JacksonJsonWriter implements JsonWriter{

    private final JsonGenerator gen;

    JacksonJsonWriter(final JsonGenerator gen) {
        this.gen = gen;
    }

    @Override
    public void beginArray() {
        call((ThrowingRunnable)gen::writeStartArray);
    }

    @Override
    public void endArray() {
        call((ThrowingRunnable)gen::writeEndArray);
    }

    @Override
    public void nullValue() {
        call((ThrowingRunnable)gen::writeNull);
    }

    @Override
    public void writeString(final String value) {
        call(()->gen.writeString(value));
    }

    @Override
    public void writeBoolean(final boolean value) {
        call(()->gen.writeBoolean(value));
    }

    @Override
    public void writeDecimal(final Decimal value) {
        call(()->{
          if(value.fitsLong()){gen.writeNumber(value.longValue());}
          else gen.writeNumber(value.toBigDecimal());
        });
    }

    @Override
    public void beginObject() {
        call((ThrowingRunnable)gen::writeStartObject);
    }

    @Override
    public void endObject() {
        call((ThrowingRunnable)gen::writeEndObject);
    }

    @Override
    public void name(final String key) {
        call(()->gen.writeName(key));
    }

    @Override
    public void flush() {
        call((ThrowingRunnable)gen::flush);
    }

}
