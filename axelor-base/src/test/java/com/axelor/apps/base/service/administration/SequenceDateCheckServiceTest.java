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
package com.axelor.apps.base.service.administration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Sequence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SequenceDateCheckServiceTest {

  private SequenceDateCheckService sequenceDateCheckService;

  @BeforeEach
  void setUp() {
    sequenceDateCheckService = new SequenceDateCheckServiceImpl();
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '"',
      value = {
        "IMMO%YYYY | false |                     | false |  | true",
        "IMMO      | false |                     | false |  | false",
        "          | true  | 'IT-%YYYY-'         | false |  | true",
        "          | true  | 'IT-'               | false |  | false",
        "IMMO      | false |                     | true  | '-%YY' | true",
        "          | true  | 'IT-%YY-'           | true  | '-' + id | true"
      })
  void testIsYearValid(
      String prefixe,
      boolean prefixGroovyOk,
      String prefixGroovy,
      boolean suffixGroovyOk,
      String suffixGroovy,
      boolean valid) {
    Sequence sequence =
        createSequence(prefixe, prefixGroovyOk, prefixGroovy, suffixGroovyOk, suffixGroovy);
    sequence.setYearlyResetOk(true);

    if (valid) {
      assertDoesNotThrow(() -> sequenceDateCheckService.isYearValid(sequence));
    } else {
      assertThrows(AxelorException.class, () -> sequenceDateCheckService.isYearValid(sequence));
    }
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '"',
      value = {
        "EXP%YY%FM | false |                 | false |  | true",
        "EXP%YY    | false |                 | false |  | false",
        "          | true  | 'EXP-%YY%FM-'   | false |  | true",
        "          | true  | 'EXP-%YY-'      | false |  | false",
        "EXP%YY    | false |                 | true  | '%FM' | true"
      })
  void testIsMonthValid(
      String prefixe,
      boolean prefixGroovyOk,
      String prefixGroovy,
      boolean suffixGroovyOk,
      String suffixGroovy,
      boolean valid) {
    Sequence sequence =
        createSequence(prefixe, prefixGroovyOk, prefixGroovy, suffixGroovyOk, suffixGroovy);
    sequence.setMonthlyResetOk(true);

    if (valid) {
      assertDoesNotThrow(() -> sequenceDateCheckService.isMonthValid(sequence));
    } else {
      assertThrows(AxelorException.class, () -> sequenceDateCheckService.isMonthValid(sequence));
    }
  }

  private Sequence createSequence(
      String prefixe,
      boolean prefixGroovyOk,
      String prefixGroovy,
      boolean suffixGroovyOk,
      String suffixGroovy) {
    Sequence sequence = new Sequence();
    sequence.setPrefixe(prefixGroovyOk ? " " : prefixe);
    sequence.setPrefixGroovyOk(prefixGroovyOk);
    sequence.setPrefixGroovy(prefixGroovy);
    sequence.setSuffixGroovyOk(suffixGroovyOk);
    sequence.setSuffixGroovy(suffixGroovy);
    if (suffixGroovyOk) {
      sequence.setSuffixe(" ");
    }
    return sequence;
  }
}
