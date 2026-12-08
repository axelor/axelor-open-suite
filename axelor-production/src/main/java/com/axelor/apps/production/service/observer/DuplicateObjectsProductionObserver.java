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
package com.axelor.apps.production.service.observer;

import com.axelor.apps.base.db.Partner;
import com.axelor.apps.base.service.app.AppBaseService;
import com.axelor.apps.base.service.event.DuplicateObjectsBeforeRemove;
import com.axelor.event.Observes;
import com.axelor.inject.Beans;
import jakarta.annotation.Priority;
import java.util.List;
import org.apache.commons.collections.CollectionUtils;

public class DuplicateObjectsProductionObserver {

  void onDuplicateObjectsBeforeRemove(
      @Observes @Priority(value = 10) DuplicateObjectsBeforeRemove event) {
    if (!Beans.get(AppBaseService.class).isApp("production")) {
      return;
    }
    managePartnerSubcontractor(event.getDuplicateObjects(), event.getOriginalObject());
  }

  /**
   * The original partner keeps the subcontractor role as soon as one of the merged partners has it,
   * unless it is an employee or a factor, which cannot hold another role. A subcontractor is never
   * a prospect.
   */
  protected void managePartnerSubcontractor(List<Object> duplicateObjects, Object originalObject) {
    if (!(originalObject instanceof Partner) || CollectionUtils.isEmpty(duplicateObjects)) {
      return;
    }
    Partner original = (Partner) originalObject;
    if (Boolean.TRUE.equals(original.getIsEmployee())
        || Boolean.TRUE.equals(original.getIsFactor())) {
      return;
    }
    boolean hasSubcontractor =
        duplicateObjects.stream()
            .map(Partner.class::cast)
            .anyMatch(duplicate -> Boolean.TRUE.equals(duplicate.getIsSubcontractor()));
    if (hasSubcontractor) {
      original.setIsSubcontractor(true);
      original.setIsProspect(false);
    }
  }
}
