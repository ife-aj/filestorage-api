package com.ife.filestorage.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

@Configuration
public class CloudinaryConfig {
    @Value("${cloudinary.cloud_name}") String cloud;
  @Value("${cloudinary.api_key}")    String key;
  @Value("${cloudinary.api_secret}") String secret;

  @Bean
  public Cloudinary cloudinary() {
    return new Cloudinary(ObjectUtils.asMap(
      "cloud_name", cloud,
      "api_key", key,
      "api_secret", secret
    ));
  }

}
