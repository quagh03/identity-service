package com.huylq.identityservice.oauth.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.huylq.identityservice.oauth.enums.GrantType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class GrantTypeConverterTest {

  private final GrantTypeConverter converter = new GrantTypeConverter();

  @ParameterizedTest
  @EnumSource(GrantType.class)
  void roundTripsEveryGrantType(GrantType grantType) {
    String column = converter.convertToDatabaseColumn(grantType);

    assertThat(column).isEqualTo(grantType.getValue());
    assertThat(converter.convertToEntityAttribute(column)).isSameAs(grantType);
  }

  @Test
  void convertsNullInBothDirections() {
    assertThat(converter.convertToDatabaseColumn(null)).isNull();
    assertThat(converter.convertToEntityAttribute(null)).isNull();
  }

  @Test
  void rejectsAnUnknownColumnValue() {
    assertThatThrownBy(() -> converter.convertToEntityAttribute("implicit"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("Unknown grant type: implicit");
  }
}
