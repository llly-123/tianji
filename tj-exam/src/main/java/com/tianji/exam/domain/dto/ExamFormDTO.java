package com.tianji.exam.domain.dto;


import com.tianji.common.validate.annotations.EnumValid;
import com.tianji.exam.constants.QuestionType;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotNull;
import java.util.List;

@Data
@ApiModel(description = "题目信息实体")
public class ExamFormDTO {

    @ApiModelProperty("题目id")
    private Long id;

    @ApiModelProperty("难度等级")
    @EnumValid(enumeration = {1,2,3},message = "题目难度错误")
    private Integer difficulty;

    @ApiModelProperty("题目名称")
    private String name;

    @ApiModelProperty("选择题选项")
    private List<String> options;

    @ApiModelProperty("本题分数")
    private Double score;

    @ApiModelProperty("题目类型，1：单选题，2：多选题，3：不定向选择题，4：判断题，5：主观题")
    @NotNull(message = "题目类型为空，请设置题目类型")
    @EnumValid(enumeration = {1,2,3,4,5}, message = "题目类型错误")
    private Integer type;

    @ApiModelProperty("题目答案")
    private String answer;
}
