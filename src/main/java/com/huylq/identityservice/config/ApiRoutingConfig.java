package com.huylq.identityservice.config;

import com.huylq.identityservice.common.web.ManagementApi;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.HandlerTypePredicate;
import org.springframework.web.servlet.config.annotation.PathMatchConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ApiRoutingConfig implements WebMvcConfigurer {

  private final String managementPrefix;

  public ApiRoutingConfig(
      @Value("${app.api.context-path}${app.api.version}") String managementPrefix) {
    this.managementPrefix = managementPrefix;
  }

  @Override
  public void configurePathMatch(PathMatchConfigurer configurer) {
    configurer.addPathPrefix(
        managementPrefix,
        HandlerTypePredicate.forAnnotation(ManagementApi.class));
  }

}
