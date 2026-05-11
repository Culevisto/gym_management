package com.gym.service;

import com.gym.dto.request.EnrollMembershipRequest;
import com.gym.dto.response.MembershipResponse;
import com.gym.entity.User;

import java.util.List;

public interface MembershipService {

    MembershipResponse enrollUser(EnrollMembershipRequest request, User enrolledBy);

    MembershipResponse cancelMembership(Long membershipId, User currentUser);

    List<MembershipResponse> getUserMemberships(Long userId, User currentUser);

    List<MembershipResponse> getMyMemberships(User user);

    List<MembershipResponse> getAllMemberships();

    MembershipResponse getMembershipById(Long membershipId);

    // Check and update expired memberships
    void updateExpiredMemberships();
}
