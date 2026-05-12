package com.example.identity_service.validator;
/* @Target: dùng để apply vào đâu */ 
// @Target({ElementType.METHOD, ElementType.FIELD, ElementType.ANNOTATION_TYPE, ElementType.CONSTRUCTOR, ElementType.PARAMETER, ElementType.TYPE_USE})

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
// @Retention(RetentionPolicy.RUNTIME)
// @Repeatable(List.class)
// @Documented
// @Constraint(
//    validatedBy = {}
// )
@Target(ElementType.FIELD) // Ví dụ: sử dụng vào biến dob trong userCreationRequest thì dùng FIELD
@Retention(RetentionPolicy.RUNTIME) /* @Retention là xem nó được xử lý lúc nào VD: khi Runtime thì nó sẽ được sử dụng*/
@Constraint(validatedBy = {DobValidator.class})
// Để khai báo 1 annotation cần dùng interface và thêm @ ở trước
public @interface DobConstraint {
    /*Dưới đây là 3 property của 1 annotation */
    String message() default "Invalid date of birth";

    int min();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

}
