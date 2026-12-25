package com.github.gv2011.jacksonadapter;

import static org.slf4j.LoggerFactory.getLogger;

import org.slf4j.Logger;

import com.fasterxml.jackson.annotation.JsonFormat.Value;
import com.github.gv2011.util.beans.imp.DefaultTypeRegistry;
import com.github.gv2011.util.beans.imp.TypeSupport;
import com.github.gv2011.util.json.Adapter;
import com.github.gv2011.util.json.JsonNode;
import com.github.gv2011.util.json.imp.JsonFactoryImp;

import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.TokenStreamFactory;
import tools.jackson.core.Version;
import tools.jackson.databind.BeanDescription.Supplier;
import tools.jackson.databind.DeserializationConfig;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.SerializationConfig;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.deser.Deserializers;
import tools.jackson.databind.ser.Serializers;


public final class ImmutableBeansModule extends JacksonModule{

    private static final Logger LOG = getLogger(ImmutableBeansModule.class);

    private static final Version VERSION = Version.unknownVersion();

    private JsonFactoryImp jsonFactory;

    private DefaultTypeRegistry typeRegistry;

    @Override
    public String getModuleName() {
        return getClass().getSimpleName();
    }

    @Override
    public Version version() {
        return VERSION;
    }

    @Override
    public void setupModule(final SetupContext context) {
        final TokenStreamFactory jacksonFactory = context.tokenStreamFactory();
        final Adapter adapter = new JacksonAdapter(jacksonFactory);
        jsonFactory = new JsonFactoryImp(adapter);
        typeRegistry = new DefaultTypeRegistry(jsonFactory);
        context.addSerializers(new SerializersImp());
        context.addDeserializers(new DeserializersImp());
    }

    class SerializersImp extends Serializers.Base {
        @Override
        public ValueSerializer<?> findSerializer(
          final SerializationConfig config, final JavaType type, final Supplier beanDescRef, final Value formatOverrides
        ) {
          final Class<?> clazz = type.getRawClass();
          return typeRegistry.findTypeForInstanceClass(clazz).map(this::createSerializer).orElse(null);
        }

//        @Override
//        public ValueSerializer<?> findSerializer(
//            final SerializationConfig config, final JavaType type, final BeanDescription beanDesc, JsonFormat.Value formatOverrides
//        ) {
//            final Class<?> clazz = type.getRawClass();
//            return typeRegistry.findTypeForInstanceClass(clazz).map(this::createSerializer).orElse(null);
//        }

        private <T> ValueSerializer<T> createSerializer(final TypeSupport<T> type) {
            return new ValueSerializer<>() {
                @Override
                public void serialize(
                    final T value, final JsonGenerator gen, final SerializationContext ctxt
                ) {
                    final JsonNode json = type.toJson(value);
                    json.write(new JacksonJsonWriter(gen));
                }
            };
        }
    }

    class DeserializersImp extends Deserializers.Base{

        @Override
        public ValueDeserializer<?> findBeanDeserializer(
            final JavaType type, final DeserializationConfig config, final Supplier beanDescRef
        ) {
            final Class<?> clazz = type.getRawClass();
            if(typeRegistry.isSupported(clazz)) {
                final ValueDeserializer<?> createDeserializer = createDeserializer(clazz);
                LOG.trace("Created deserializer for {}.", clazz);
                return createDeserializer;
            }
            else {
                LOG.trace("{} is not supported.", clazz);
                return null;
            }
        }

        private <T> ValueDeserializer<T> createDeserializer(final Class<T> clazz) {
            final TypeSupport<T> type = typeRegistry.type(clazz);
            return new ValueDeserializer<>() {
                @Override
                public T deserialize(final JsonParser p, final DeserializationContext ctxt){
                    return type.parse(JacksonAdapter.deserialize(jsonFactory, p));
                }
            };
        }

        @Override
        public boolean hasDeserializerFor(final DeserializationConfig config, final Class<?> valueType) {
            return typeRegistry.isSupported(valueType);
        }
    }

}
