package com.clinicwaiting;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Adds login and logout to Swagger. Spring Security handles them, so they have no controller. */
@Configuration
@ConditionalOnProperty("springdoc.api-docs.enabled")
public class ApiDocsConfig {

    @Bean
    OpenApiCustomizer loginAndLogout() {
        return api -> api
                .path("/api/login", new PathItem().post(operation("Log in as a worker")
                        .requestBody(new RequestBody().required(true).content(loginForm()))
                        .responses(responses("204", "The worker is logged in")
                                .addApiResponse("401", new ApiResponse().description("Wrong username or password")))))
                .path("/api/logout", new PathItem().post(operation("Log out")
                        .responses(responses("204", "Nobody is logged in now"))));
    }

    private static Operation operation(String summary) {
        return new Operation().summary(summary).tags(List.of("Worker login"));
    }

    private static ApiResponses responses(String code, String description) {
        return new ApiResponses().addApiResponse(code, new ApiResponse().description(description));
    }

    private static Content loginForm() {
        return new Content().addMediaType("application/x-www-form-urlencoded", new MediaType()
                .schema(new ObjectSchema()
                        .addProperty("username", new StringSchema().example("worker"))
                        .addProperty("password", new StringSchema().format("password"))
                        .required(List.of("username", "password"))));
    }
}
