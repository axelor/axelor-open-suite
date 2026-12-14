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
package com.axelor.apps.base.db.repo;

import com.axelor.common.ObjectUtils;
import com.axelor.inject.Beans;
import com.axelor.mail.db.MailFollower;
import com.axelor.mail.db.repo.MailFollowerRepository;
import com.axelor.team.db.Team;
import com.axelor.team.db.repo.TeamRepository;
import java.util.Objects;

public class TeamBaseRepository extends TeamRepository {

  @Override
  public Team save(Team entity) {
    Team team = super.save(entity);
    if (ObjectUtils.isEmpty(team.getMembers())) {
      unfollowUsers(team);
    }
    return team;
  }

  protected void unfollowUsers(Team team) {
    MailFollowerRepository mailFollowerRepository = Beans.get(MailFollowerRepository.class);
    mailFollowerRepository.findAll(team).stream()
        .map(MailFollower::getUser)
        .filter(Objects::nonNull)
        .forEach(user -> mailFollowerRepository.unfollow(team, user));
  }
}
