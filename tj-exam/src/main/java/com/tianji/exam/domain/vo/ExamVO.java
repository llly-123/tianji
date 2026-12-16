package com.tianji.exam.domain.vo;


import com.tianji.exam.domain.dto.ExamFormDTO;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

@Data
@ApiModel(description = "考试内容返回")
public class ExamVO {
    @ApiModelProperty("考试记录id")
    private Long id;
    @ApiModelProperty("题目内容")
    private List<ExamFormDTO> questions;
}
