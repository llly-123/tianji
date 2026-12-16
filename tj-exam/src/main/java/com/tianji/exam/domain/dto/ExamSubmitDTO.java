package com.tianji.exam.domain.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
@ApiModel(description = "提交考试结果")
public class ExamSubmitDTO {

    @ApiModelProperty("考试记录id")
    @NotNull(message = "考试记录id不能为空")
    private Long id;

    @ApiModelProperty("答题内容")
    @NotEmpty(message = "答题内容不能为空")
    private List<ExamDetailDTO> examDetails;
}
