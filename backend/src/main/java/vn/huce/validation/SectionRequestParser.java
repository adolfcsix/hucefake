package vn.huce.validation;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import vn.huce.dto.SectionAssignmentRequest;
import vn.huce.dto.SectionTargetGroupsRequest;
import vn.huce.exception.ApiFailure;

/** Parse and validate the existing JSON contract after authorization and version checks.
 * The unmodified request remains available to the idempotency layer.
 */
public final class SectionRequestParser {
    private SectionRequestParser() {
    }

    public static SectionAssignmentRequest assignment(Map<String, Object> input) {
        long staffId = id(input.get("staffId"), "staffId", "Giảng viên chính");
        Set<Long> assistants = ids(input.get("assistantIds"), "assistantIds", "trợ giảng");
        if (assistants.contains(staffId)) {
            throw invalidField("assistantIds", "Giảng viên chính không thể đồng thời là trợ giảng.");
        }
        return new SectionAssignmentRequest(staffId, assistants);
    }

    public static SectionTargetGroupsRequest groups(Map<String, Object> input) {
        return new SectionTargetGroupsRequest(ids(input.get("groupIds"), "groupIds", "lớp hành chính"));
    }

    private static Set<Long> ids(Object value, String field, String label) {
        if (value == null) {
            return Set.of();
        }
        if (!(value instanceof List<?> list) || list.size() > 200) {
            throw invalidField(field, "Danh sách " + label + " phải là một mảng có tối đa 200 mục.");
        }
        Set<Long> result = new LinkedHashSet<>();
        for (Object item : list) {
            result.add(id(item, field, "Mã " + label));
        }
        return result;
    }

    private static long id(Object value, String field, String label) {
        try {
            return Inputs.id(value);
        } catch (ApiFailure error) {
            throw invalidField(field, label + " không hợp lệ.");
        }
    }

    private static ApiFailure invalidField(String field, String message) {
        return new ApiFailure(400, "VALIDATION_ERROR", message, Map.of("field", field));
    }
}
