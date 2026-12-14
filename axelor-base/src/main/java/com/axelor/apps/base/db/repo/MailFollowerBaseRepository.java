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

import com.axelor.db.JPA;
import com.axelor.mail.db.MailFollower;
import com.axelor.mail.db.repo.MailFollowerRepository;
import com.axelor.team.db.Team;
import com.google.inject.persist.Transactional;

public class MailFollowerBaseRepository extends MailFollowerRepository {

  @Override
  @Transactional(rollbackOn = {Exception.class})
  public void unfollow(MailFollower follower) {
    Team team = getFollowedTeam(follower);
    if (team == null) {
      super.unfollow(follower);
      return;
    }
    unfollow(team, follower.getUser());
  }

  protected Team getFollowedTeam(MailFollower follower) {
    if (follower == null
        || follower.getUser() == null
        || !Team.class.getName().equals(follower.getRelatedModel())) {
      return null;
    }
    return JPA.find(Team.class, follower.getRelatedId());
  }
}
