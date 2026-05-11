package com.gym.service.impl;

import com.gym.dto.request.EnrollMembershipRequest;
import com.gym.dto.response.MembershipResponse;
import com.gym.entity.Membership;
import com.gym.entity.User;
import com.gym.enums.MembershipStatus;
import com.gym.enums.Role;
import com.gym.exception.AccessDeniedException;
import com.gym.exception.ResourceNotFoundException;
import com.gym.repository.MembershipRepository;
import com.gym.repository.UserRepository;
import com.gym.service.MembershipService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class MembershipServiceImpl implements MembershipService {

    private final MembershipRepository membershipRepository;
    private final UserRepository userRepository;

    @Override
    public MembershipResponse enrollUser(EnrollMembershipRequest request, User enrolledBy) {
        User user = userRepository.findById(request.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + request.getUserId()));

        // Manager can only enroll their own students
        if (enrolledBy.getRole() == Role.MANAGER) {
            boolean isMyStudent = user.getCreatedBy() != null &&
                                  user.getCreatedBy().getId().equals(enrolledBy.getId());
            if (!isMyStudent) {
                throw new AccessDeniedException("You can only enroll your own students");
            }
        }

        LocalDate startDate = request.getStartDate();
        LocalDate endDate = startDate.plusMonths(request.getDurationMonths());

        Membership membership = Membership.builder()
                .planName(request.getPlanName())
                .price(request.getPrice())
                .workoutType(request.getWorkoutType())
                .status(MembershipStatus.ACTIVE)
                .startDate(startDate)
                .endDate(endDate)
                .durationMonths(request.getDurationMonths())
                .user(user)
                .enrolledBy(enrolledBy)
                .build();

        return toResponse(membershipRepository.save(membership));
    }

    @Override
    public MembershipResponse cancelMembership(Long membershipId, User currentUser) {
        Membership membership = getMembershipEntityById(membershipId);

        if (currentUser.getRole() == Role.USER && !membership.getUser().getId().equals(currentUser.getId())) {
            throw new AccessDeniedException("You can only cancel your own memberships");
        }

        if (membership.getStatus() == MembershipStatus.CANCELLED) {
            throw new IllegalArgumentException("Membership is already cancelled");
        }

        membership.setStatus(MembershipStatus.CANCELLED);
        return toResponse(membershipRepository.save(membership));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MembershipResponse> getUserMemberships(Long userId, User currentUser) {
        if (currentUser.getRole() == Role.USER && !currentUser.getId().equals(userId)) {
            throw new AccessDeniedException("You can only view your own memberships");
        }
        return membershipRepository.findByUserId(userId)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<MembershipResponse> getMyMemberships(User user) {
        return membershipRepository.findByUserId(user.getId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<MembershipResponse> getAllMemberships() {
        return membershipRepository.findAll()
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public MembershipResponse getMembershipById(Long membershipId) {
        return toResponse(getMembershipEntityById(membershipId));
    }

    @Override
    @Scheduled(cron = "0 0 0 * * *") // runs every midnight
    public void updateExpiredMemberships() {
        List<Membership> expired = membershipRepository.findExpiringSoon(LocalDate.now());
        expired.forEach(m -> {
            if (m.getEndDate().isBefore(LocalDate.now())) {
                m.setStatus(MembershipStatus.EXPIRED);
            }
        });
        membershipRepository.saveAll(expired);
    }

    private MembershipResponse toResponse(Membership m) {
        return MembershipResponse.builder()
                .id(m.getId())
                .planName(m.getPlanName())
                .price(m.getPrice())
                .workoutType(m.getWorkoutType())
                .status(m.getStatus())
                .startDate(m.getStartDate())
                .endDate(m.getEndDate())
                .durationMonths(m.getDurationMonths())
                .userId(m.getUser().getId())
                .userName(m.getUser().getFullName())
                .enrolledById(m.getEnrolledBy() != null ? m.getEnrolledBy().getId() : null)
                .enrolledByName(m.getEnrolledBy() != null ? m.getEnrolledBy().getFullName() : null)
                .createdAt(m.getCreatedAt())
                .build();
    }

    private Membership getMembershipEntityById(Long id) {
        return membershipRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Membership not found with id: " + id));
    }
}
