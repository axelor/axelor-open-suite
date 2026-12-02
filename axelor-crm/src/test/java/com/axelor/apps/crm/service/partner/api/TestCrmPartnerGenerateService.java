/*
 * Axelor Business Solutions
 *
 * Copyright (C) 2005-2026 Axelor (<http://axelor.com>).
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.axelor.apps.crm.service.partner.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TestCrmPartnerGenerateService {

  private CrmPartnerGenerateServiceImpl crmPartnerGenerateService;

  @BeforeEach
  void setUp() {
    crmPartnerGenerateService =
        new CrmPartnerGenerateServiceImpl(null, null, null, null, null, null, null, null, null);
  }

  @ParameterizedTest
  @CsvSource({
    "00, 0", "01, 1", "02, 2", "03, 3", "11, 11", "12, 12", "21, 21", "22, 22", "31, 31", "32, 32",
    "41, 41", "42, 42", "51, 51", "52, 52", "53, 53"
  })
  void testGetSizeSelectFromEmployeeRangeCode(String employeeRangeCode, int expectedSizeSelect) {
    assertEquals(expectedSizeSelect, crmPartnerGenerateService.getSizeSelect(employeeRangeCode));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"NN", "1", "123", " 12"})
  void testGetSizeSelectWithoutMatchingOption(String employeeRangeCode) {
    assertNull(crmPartnerGenerateService.getSizeSelect(employeeRangeCode));
  }
}
