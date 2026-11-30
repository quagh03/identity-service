package com.huylq.identityservice.oauth.entity;

import com.huylq.identityservice.oauth.enums.GrantType;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter
public class GrantTypeConverter implements AttributeConverter<GrantType, String> {

  @Override
  public String convertToDatabaseColumn(GrantType grantType) {
    return grantType == null ? null : grantType.getValue();
  }

  @Override
  public GrantType convertToEntityAttribute(String value) {
    return value == null ? null : GrantType.fromValue(value);
  }
}
