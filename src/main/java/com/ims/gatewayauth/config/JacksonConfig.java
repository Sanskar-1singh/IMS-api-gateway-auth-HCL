    package com.ims.gatewayauth.config;

    import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
    import org.springframework.context.annotation.Bean;
    import org.springframework.context.annotation.Configuration;

    import tools.jackson.databind.cfg.CoercionAction;
    import tools.jackson.databind.cfg.CoercionInputShape;
    import tools.jackson.databind.type.LogicalType;

    @Configuration
    public class JacksonConfig {

        @Bean
        public JsonMapperBuilderCustomizer strictStringCoercion() {

            return builder -> builder.withCoercionConfig(
                    LogicalType.Textual,
                    config -> config
                            .setCoercion(
                                    CoercionInputShape.Integer,
                                    CoercionAction.Fail
                            )
                            .setCoercion(
                                    CoercionInputShape.Float,
                                    CoercionAction.Fail
                            )
                            .setCoercion(
                                    CoercionInputShape.Boolean,
                                    CoercionAction.Fail
                            )
                            .setCoercion(
                                    CoercionInputShape.Array,
                                    CoercionAction.Fail
                            )
                            .setCoercion(
                                    CoercionInputShape.Object,
                                    CoercionAction.Fail
                            )
            );
        }
    }