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
package com.axelor.apps.account.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import com.axelor.apps.account.db.Account;
import com.axelor.apps.account.db.AccountType;
import com.axelor.apps.account.db.Invoice;
import com.axelor.apps.account.db.Move;
import com.axelor.apps.account.db.MoveLine;
import com.axelor.apps.account.db.repo.AccountTypeRepository;
import com.axelor.apps.account.db.repo.InvoiceRepository;
import com.axelor.apps.account.db.repo.IrrecoverableCustomerLineRepository;
import com.axelor.apps.account.db.repo.IrrecoverableRepository;
import com.axelor.apps.account.db.repo.ManagementObjectRepository;
import com.axelor.apps.account.db.repo.MoveLineRepository;
import com.axelor.apps.account.db.repo.PaymentScheduleLineRepository;
import com.axelor.apps.account.db.repo.PaymentScheduleRepository;
import com.axelor.apps.account.exception.AccountExceptionMessage;
import com.axelor.apps.account.service.app.AppAccountService;
import com.axelor.apps.account.service.config.AccountConfigService;
import com.axelor.apps.account.service.move.MoveCreateService;
import com.axelor.apps.account.service.move.MoveToolService;
import com.axelor.apps.account.service.move.MoveValidateService;
import com.axelor.apps.account.service.moveline.MoveLineCreateService;
import com.axelor.apps.account.service.moveline.MoveLineToolService;
import com.axelor.apps.account.service.reconcile.ReconcileService;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.service.CurrencyService;
import com.axelor.apps.base.service.administration.SequenceService;
import com.axelor.apps.base.service.tax.TaxService;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IrrecoverableServiceTest {

  private IrrecoverableService irrecoverableService;

  @BeforeEach
  void setUp() {
    irrecoverableService =
        new IrrecoverableService(
            mock(AppAccountService.class),
            mock(SequenceService.class),
            mock(MoveToolService.class),
            mock(MoveCreateService.class),
            mock(MoveValidateService.class),
            mock(MoveLineCreateService.class),
            mock(MoveLineRepository.class),
            mock(ReconcileService.class),
            mock(TaxService.class),
            mock(TaxAccountService.class),
            mock(PaymentScheduleService.class),
            mock(PaymentScheduleRepository.class),
            mock(PaymentScheduleLineRepository.class),
            mock(AccountConfigService.class),
            mock(IrrecoverableCustomerLineRepository.class),
            mock(InvoiceRepository.class),
            mock(ManagementObjectRepository.class),
            mock(IrrecoverableRepository.class),
            mock(CurrencyService.class),
            mock(MoveLineToolService.class));
  }

  @Test
  void checkMoveLineCanPassInIrrecoverable_moveWithoutInvoice_isRefused() {
    MoveLine moveLine = createMoveLine(null, AccountTypeRepository.TYPE_RECEIVABLE, "0");

    assertRefused(moveLine, AccountExceptionMessage.MOVE_LINE_IRRECOVERABLE_NO_INVOICE);
  }

  @Test
  void checkMoveLineCanPassInIrrecoverable_payableAccount_isRefused() {
    MoveLine moveLine = createMoveLine(new Invoice(), AccountTypeRepository.TYPE_PAYABLE, "0");

    assertRefused(moveLine, AccountExceptionMessage.MOVE_LINE_IRRECOVERABLE_NOT_RECEIVABLE_ACCOUNT);
  }

  @Test
  void checkMoveLineCanPassInIrrecoverable_accountWithoutType_isRefused() {
    MoveLine moveLine = createMoveLine(new Invoice(), null, "0");

    assertRefused(moveLine, AccountExceptionMessage.MOVE_LINE_IRRECOVERABLE_NOT_RECEIVABLE_ACCOUNT);
  }

  @Test
  void checkMoveLineCanPassInIrrecoverable_settledLine_isRefused() {
    MoveLine moveLine =
        createMoveLine(new Invoice(), AccountTypeRepository.TYPE_RECEIVABLE, "1200");

    assertRefused(moveLine, AccountExceptionMessage.MOVE_LINE_IRRECOVERABLE_ALREADY_SETTLED);
  }

  @Test
  void checkMoveLineCanPassInIrrecoverable_unsettledCustomerLineOfInvoice_isAccepted() {
    MoveLine moveLine =
        createMoveLine(new Invoice(), AccountTypeRepository.TYPE_RECEIVABLE, "647.28");

    assertDoesNotThrow(() -> irrecoverableService.checkMoveLineCanPassInIrrecoverable(moveLine));
  }

  protected void assertRefused(MoveLine moveLine, String expectedMessage) {
    AxelorException exception =
        assertThrows(
            AxelorException.class,
            () -> irrecoverableService.checkMoveLineCanPassInIrrecoverable(moveLine));
    assertEquals(expectedMessage, exception.getMessage());
  }

  protected MoveLine createMoveLine(
      Invoice invoice, String accountTypeTechnicalType, String amountPaid) {
    Move move = new Move();
    move.setInvoice(invoice);

    Account account = new Account();
    account.setReconcileOk(true);
    if (accountTypeTechnicalType != null) {
      AccountType accountType = new AccountType();
      accountType.setTechnicalTypeSelect(accountTypeTechnicalType);
      account.setAccountType(accountType);
    }

    MoveLine moveLine = new MoveLine();
    moveLine.setMove(move);
    moveLine.setAccount(account);
    moveLine.setDebit(new BigDecimal("1200"));
    moveLine.setAmountPaid(new BigDecimal(amountPaid));
    return moveLine;
  }
}
