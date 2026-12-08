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
package com.axelor.apps.base.service.observer;

import com.axelor.apps.base.db.Partner;
import com.axelor.apps.base.service.event.DuplicateObjectsBeforeRemove;
import com.axelor.db.mapper.Mapper;
import com.axelor.event.Observes;
import jakarta.annotation.Priority;
import java.util.List;
import org.apache.commons.collections.CollectionUtils;

public class DuplicateObjectsBaseObserver {

  void onDuplicateObjectsBeforeRemove(
      @Observes @Priority(value = 10) DuplicateObjectsBeforeRemove event) {
    managePartnerRoles(event.getDuplicateObjects(), event.getOriginalObject());
  }

  /**
   * The generic merge only copies a value from a duplicate when the one of the original is empty,
   * which a boolean never is. The customer and supplier roles, which can be held together, are
   * therefore combined here: the original keeps a role as soon as one of the merged partners has
   * it. The employee and factor partners cannot hold another role, so they receive none. A customer
   * is never a prospect, which the form also enforces.
   */
  protected void managePartnerRoles(List<Object> duplicateObjects, Object originalObject) {
    if (!(originalObject instanceof Partner) || CollectionUtils.isEmpty(duplicateObjects)) {
      return;
    }
    Partner original = (Partner) originalObject;
    if (Boolean.TRUE.equals(original.getIsEmployee()) || isFactor(original)) {
      return;
    }
    for (Object duplicateObject : duplicateObjects) {
      Partner duplicate = (Partner) duplicateObject;
      if (Boolean.TRUE.equals(duplicate.getIsCustomer())) {
        original.setIsCustomer(true);
        original.setIsProspect(false);
      }
      if (Boolean.TRUE.equals(duplicate.getIsSupplier())) {
        original.setIsSupplier(true);
      }
    }
  }

  /** The factor property belongs to the account module, which this module cannot reference. */
  private boolean isFactor(Partner partner) {
    return Boolean.TRUE.equals(Mapper.of(Partner.class).get(partner, "isFactor"));
  }
}
