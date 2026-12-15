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
package com.axelor.apps.account.service.observer;

import com.axelor.apps.account.db.AccountingSituation;
import com.axelor.apps.account.db.repo.AccountingSituationRepository;
import com.axelor.apps.account.service.AccountCustomerService;
import com.axelor.apps.base.AxelorException;
import com.axelor.apps.base.db.Partner;
import com.axelor.apps.base.service.event.DuplicateObjectsAfterRemove;
import com.axelor.common.StringUtils;
import com.axelor.db.JPA;
import com.axelor.event.Observes;
import com.axelor.inject.Beans;
import jakarta.annotation.Priority;
import jakarta.persistence.Query;
import java.util.List;

public class DuplicateObjectsAccountObserver {

  void onDuplicateObjectsAfterRemove(
      @Observes @Priority(value = 10) DuplicateObjectsAfterRemove event) throws AxelorException {
    if (!(event.getOriginalObject() instanceof Partner)) {
      return;
    }
    Partner partner = JPA.find(Partner.class, ((Partner) event.getOriginalObject()).getId());
    manageMoveLinePartnerFields(partner);
    List<AccountingSituation> accountingSituationList =
        Beans.get(AccountingSituationRepository.class)
            .all()
            .filter("self.partner = :partner AND self.company IS NOT NULL")
            .bind("partner", partner)
            .fetch();
    AccountCustomerService accountCustomerService = Beans.get(AccountCustomerService.class);
    for (AccountingSituation accountingSituation : accountingSituationList) {
      accountCustomerService.updateAccountingSituationCustomerAccount(
          accountingSituation, true, true, false);
    }
  }

  protected void manageMoveLinePartnerFields(Partner partner) {
    boolean updatePartnerSeq = StringUtils.notEmpty(partner.getPartnerSeq());
    Query query =
        JPA.em()
            .createQuery(
                "UPDATE com.axelor.apps.account.db.MoveLine self"
                    + " SET self.partnerId = :partnerId, self.partnerFullName = :partnerFullName"
                    + (updatePartnerSeq ? ", self.partnerSeq = :partnerSeq" : "")
                    + " WHERE self.partner = :partner"
                    + " AND self.partnerId NOT IN (0, :partnerId)");
    query.setParameter("partnerId", partner.getId());
    query.setParameter("partnerFullName", partner.getSimpleFullName());
    if (updatePartnerSeq) {
      query.setParameter("partnerSeq", partner.getPartnerSeq());
    }
    query.setParameter("partner", partner);
    query.executeUpdate();
  }
}
