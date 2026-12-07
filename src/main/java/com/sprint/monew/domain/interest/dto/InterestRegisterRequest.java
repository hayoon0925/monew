package com.sprint.monew.domain.interest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

@Schema(description = "관심사 정보")
public record InterestRegisterRequest(

    @Schema(description = "관심사 이름")
    @NotBlank(message = "관심사 이름은 필수입니다.")
    @Size(min = 1, max = 50, message = "관심사 이름은 1~50자입니다.")
    String name,

    @Schema(description = "관련 키워드 목록")
    @NotEmpty(message = "키워드는 1개 이상 필요합니다.")
    @Size(min = 1, max = 10, message = "키워드는 1~10개입니다.")
    List<@NotBlank(message = "빈 키워드는 넣을 수 없습니다.") String> keywords
) {
}
