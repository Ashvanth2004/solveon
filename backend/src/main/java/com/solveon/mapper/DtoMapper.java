package com.solveon.mapper;

import com.solveon.dto.admin.CreateReportRequest.ReportDto;
import com.solveon.dto.discussion.ChatMessageDto;
import com.solveon.dto.notification.NotificationDto;
import com.solveon.dto.problem.AttachmentDto;
import com.solveon.dto.problem.CategoryDto;
import com.solveon.dto.problem.DomainDto;
import com.solveon.dto.problem.ProblemDto;
import com.solveon.dto.solution.CommentDto;
import com.solveon.dto.solution.SolutionDto;
import com.solveon.dto.user.ReputationTransactionDto;
import com.solveon.dto.user.UserProfileDto;
import com.solveon.dto.user.UserSummaryDto;
import com.solveon.entity.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class DtoMapper {

    private DtoMapper() {}

    public static List<String> parseSkills(String skillsCsv) {
        if (skillsCsv == null || skillsCsv.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(skillsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
    }

    public static String joinSkills(List<String> skills) {
        if (skills == null || skills.isEmpty()) {
            return "";
        }
        return skills.stream()
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .collect(java.util.stream.Collectors.joining(", "));
    }

    public static UserSummaryDto toUserSummary(User user) {
        return new UserSummaryDto(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getAvatarUrl(),
                user.getReputationPoints(),
                parseSkills(user.getSkills())
        );
    }

    public static UserProfileDto toUserProfile(
            User user,
            boolean includePrivateFields,
            long problemsPostedCount,
            long problemsSolvedCount,
            long solutionsSubmittedCount,
            long acceptedSolutionsCount,
            long aiVerifiedCount,
            List<ReputationTransaction> recentTransactions) {
        List<String> roles = user.getRoles().stream()
                .map(r -> r.getName().name())
                .sorted()
                .toList();

        List<ReputationTransactionDto> txDtos = recentTransactions == null
                ? List.of()
                : recentTransactions.stream().map(DtoMapper::toReputationTransaction).toList();

        return new UserProfileDto(
                user.getId(),
                user.getUsername(),
                includePrivateFields ? user.getEmail() : null,
                user.getFullName(),
                user.getBio(),
                user.getAvatarUrl(),
                parseSkills(user.getSkills()),
                user.getReputationPoints(),
                roles,
                user.getIsSuspended(),
                user.getThemePreference(),
                user.getNotifySolutions(),
                user.getNotifyComments(),
                user.getNotifyMessages(),
                user.getNotifyUpvotes(),
                user.getPrimaryDomainSlug(),
                user.getAiAutoTriage(),
                problemsPostedCount,
                problemsSolvedCount,
                solutionsSubmittedCount,
                acceptedSolutionsCount,
                aiVerifiedCount,
                user.getCreatedAt(),
                txDtos
        );
    }

    public static ReputationTransactionDto toReputationTransaction(ReputationTransaction tx) {
        return new ReputationTransactionDto(
                tx.getId(),
                tx.getPoints(),
                tx.getReason().name(),
                tx.getSourceType(),
                tx.getSourceId(),
                tx.getDescription(),
                tx.getCreatedAt()
        );
    }

    public static CategoryDto toCategoryDto(Category c, Long problemCount) {
        if (c == null) return null;
        return new CategoryDto(
                c.getId(),
                c.getName(),
                c.getSlug(),
                c.getDescription(),
                c.getIcon(),
                c.getColor(),
                problemCount
        );
    }

    public static DomainDto toDomainDto(Domain d, Long problemCount) {
        if (d == null) return null;
        return new DomainDto(
                d.getId(),
                d.getSlug(),
                d.getName(),
                d.getShortLabel(),
                d.getDescription(),
                d.getIcon(),
                d.getColor(),
                problemCount
        );
    }

    public static AttachmentDto toAttachmentDto(Attachment a) {
        return new AttachmentDto(
                a.getId(),
                a.getFileName(),
                a.getContentType(),
                a.getFileSize(),
                a.getUrl(),
                a.getCreatedAt()
        );
    }

    public static ProblemDto toProblemDto(Problem p, List<Attachment> attachments) {
        List<String> tags = p.getTags().stream()
                .map(Tag::getName)
                .sorted()
                .toList();
        List<AttachmentDto> attachmentDtos = attachments == null
                ? List.of()
                : attachments.stream().map(DtoMapper::toAttachmentDto).toList();

        return new ProblemDto(
                p.getId(),
                p.getTitle(),
                p.getSlug(),
                p.getDescription(),
                p.getCodeSnippet(),
                p.getProgrammingLanguage(),
                p.getContextType(),
                p.getAiTriageSummary(),
                p.getDifficulty(),
                p.getStatus(),
                p.getIsUrgent(),
                p.getViewCount(),
                p.getSolutionCount(),
                p.getAcceptedSolutionId(),
                toUserSummary(p.getAuthor()),
                toCategoryDto(p.getCategory(), null),
                toDomainDto(p.getDomain(), null),
                tags,
                attachmentDtos,
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    public static CommentDto toCommentDto(Comment c) {
        return new CommentDto(
                c.getId(),
                c.getProblem() != null ? c.getProblem().getId() : null,
                c.getSolution() != null ? c.getSolution().getId() : null,
                toUserSummary(c.getAuthor()),
                c.getContent(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    public static SolutionDto toSolutionDto(
            Solution s,
            boolean upvotedByCurrentUser,
            List<Comment> comments) {
        List<CommentDto> commentDtos = comments == null
                ? List.of()
                : comments.stream().map(DtoMapper::toCommentDto).toList();
        return new SolutionDto(
                s.getId(),
                s.getProblem().getId(),
                s.getProblem().getTitle(),
                toUserSummary(s.getAuthor()),
                s.getAuthorType(),
                s.getIsAiVerified(),
                s.getVerifiedBy() != null ? s.getVerifiedBy().getUsername() : null,
                s.getContent(),
                s.getCodeSnippet(),
                s.getProgrammingLanguage(),
                s.getUpvoteCount(),
                s.getIsAccepted(),
                upvotedByCurrentUser,
                commentDtos,
                s.getCreatedAt(),
                s.getUpdatedAt()
        );
    }

    public static ChatMessageDto toChatMessageDto(Message m) {
        return new ChatMessageDto(
                m.getId(),
                m.getProblem().getId(),
                m.getSender().getId(),
                m.getSender().getUsername(),
                m.getSender().getAvatarUrl(),
                m.getContent(),
                m.getMessageType(),
                m.getCreatedAt()
        );
    }

    public static NotificationDto toNotificationDto(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getMessage(),
                n.getLinkUrl(),
                n.getReferenceId(),
                n.getIsRead(),
                n.getActor() != null ? n.getActor().getUsername() : null,
                n.getActor() != null ? n.getActor().getAvatarUrl() : null,
                n.getCreatedAt()
        );
    }

    public static ReportDto toReportDto(Report r) {
        return new ReportDto(
                r.getId(),
                r.getReporter().getUsername(),
                r.getTargetType(),
                r.getTargetId(),
                r.getReason(),
                r.getDetails(),
                r.getStatus(),
                r.getResolutionNotes(),
                r.getResolvedBy() != null ? r.getResolvedBy().getUsername() : null,
                r.getResolvedAt(),
                r.getCreatedAt()
        );
    }
}
