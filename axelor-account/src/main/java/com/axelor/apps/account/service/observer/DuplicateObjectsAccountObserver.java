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
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.base.service.event.DuplicateObjectsAfterRemove;
import com.axelor.apps.base.service.event.DuplicateObjectsBeforeRemove;
import com.axelor.common.StringUtils;
import com.axelor.db.JPA;
import com.axelor.event.Observes;
import com.axelor.inject.Beans;
import jakarta.annotation.Priority;
import jakarta.persistence.Query;
import java.util.List;
import org.apache.commons.collections.CollectionUtils;

public class DuplicateObjectsAccountObserver {

  void onDuplicateObjectsBeforeRemove(
      @Observes @Priority(value = 10) DuplicateObjectsBeforeRemove event) {
    if (!Beans.get(AppBaseService.class).isApp("account")) {
      return;
    }
    managePartnerThirdPartyPayer(event.getDuplicateObjects(), event.getOriginalObject());
    manageMoveLinePartnerFields(event.getDuplicateObjects(), event.getOriginalObject());
  }

  /**
   * The original partner keeps the third-party payer role as soon as one of the merged partners has
   * it, provided that the partner is a customer or a supplier once merged (the form only shows the
   * property then). It is never given to an employee or a factor, which cannot hold another role.
   * The condition is computed from the merged partners, not from the state left by the other
   * observers, whose order is not guaranteed.
   */
  protected void managePartnerThirdPartyPayer(
      List<Object> duplicateObjects, Object originalObject) {
    if (!(originalObject instanceof Partner) || CollectionUtils.isEmpty(duplicateObjects)) {
      return;
    }
    Partner original = (Partner) originalObject;
    if (Boolean.TRUE.equals(original.getIsEmployee())
        || Boolean.TRUE.equals(original.getIsFactor())) {
      return;
    }
    boolean isCustomerOrSupplier =
        isCustomerOrSupplier(original)
            || duplicateObjects.stream()
                .map(Partner.class::cast)
                .anyMatch(this::isCustomerOrSupplier);
    if (!isCustomerOrSupplier) {
      return;
    }
    boolean hasThirdPartyPayer =
        duplicateObjects.stream()
            .map(Partner.class::cast)
            .anyMatch(duplicate -> Boolean.TRUE.equals(duplicate.getIsThirdPartyPayer()));
    if (hasThirdPartyPayer) {
      original.setIsThirdPartyPayer(true);
    }
  }

  protected void manageMoveLinePartnerFields(List<Object> duplicateObjects, Object originalObject) {
    if (!(originalObject instanceof Partner) || CollectionUtils.isEmpty(duplicateObjects)) {
      return;
    }
    Partner originalPartner = (Partner) originalObject;
    boolean updatePartnerSeq = StringUtils.notEmpty(originalPartner.getPartnerSeq());
    Query query =
        JPA.em()
            .createQuery(
                "UPDATE com.axelor.apps.account.db.MoveLine self"
                    + " SET self.partnerId = :partnerId, self.partnerFullName = :partnerFullName"
                    + (updatePartnerSeq ? ", self.partnerSeq = :partnerSeq" : "")
                    + " WHERE self.partner IN (:duplicates)"
                    + " AND (self.partnerSeq IS NOT NULL OR self.partnerFullName IS NOT NULL)");
    query.setParameter("partnerId", originalPartner.getId());
    query.setParameter("partnerFullName", originalPartner.getSimpleFullName());
    if (updatePartnerSeq) {
      query.setParameter("partnerSeq", originalPartner.getPartnerSeq());
    }
    query.setParameter("duplicates", duplicateObjects);
    query.executeUpdate();
  }

  void onDuplicateObjectsAfterRemove(
      @Observes @Priority(value = 10) DuplicateObjectsAfterRemove event) throws AxelorException {
    if (!(event.getOriginalObject() instanceof Partner)) {
      return;
    }
    Partner partner = JPA.find(Partner.class, ((Partner) event.getOriginalObject()).getId());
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

  private boolean isCustomerOrSupplier(Partner partner) {
    return Boolean.TRUE.equals(partner.getIsCustomer())
        || Boolean.TRUE.equals(partner.getIsSupplier());
  }
}
