package kg.bishkek.jolshare.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import kg.bishkek.jolshare.domain.CommuterProfile.MemberType;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegistrationForm {
    @NotBlank(message = "Укажите ФИО.")
    @Size(max = 120, message = "ФИО должно быть не длиннее 120 символов.")
    private String fullName;

    @NotBlank(message = "Укажите номер телефона.")
    @Pattern(regexp = "^\\+996\\d{9}$", message = "Номер должен быть в формате +996XXXXXXXXX.")
    private String phoneNumber;

    @NotBlank(message = "Придумайте пароль.")
    @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов.")
    private String password;

    @NotBlank(message = "Укажите номер ID-паспорта.")
    private String idPassportNumber;

    @NotNull(message = "Выберите роль.")
    private MemberType memberType;

    private String driverLicenseNumber;
    private String carDetails;
    private String plateNumber;
}
