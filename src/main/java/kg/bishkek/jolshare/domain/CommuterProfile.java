package kg.bishkek.jolshare.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "commuter_profiles")
@Getter
@Setter
@NoArgsConstructor
public class CommuterProfile {
    public enum MemberType { DRIVER, PASSENGER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberType memberType;

    @NotBlank
    private String communityArea;

    @Min(80)
    @Max(100)
    private int trustScore;

    private String carDetails;
    private String plateNumber;

    @Column(length = 512)
    private String photoUrl;

    @Column(unique = true)
    private String phoneNumber;

    private String passwordHash;

    @Column(unique = true, length = 64)
    private String idPassportFingerprint;

    @Column(length = 4)
    private String idPassportLastFour;

    @Column(nullable = false)
    private boolean idVerified;

    @Column(unique = true, length = 64)
    private String driverLicenseFingerprint;

    @Column(length = 4)
    private String driverLicenseLastFour;

    @Column(nullable = false)
    private boolean licenseVerified;

    public CommuterProfile(String fullName, MemberType memberType, String communityArea, int trustScore,
                           String carDetails, String plateNumber) {
        this.fullName = fullName;
        this.memberType = memberType;
        this.communityArea = communityArea;
        this.trustScore = trustScore;
        this.carDetails = carDetails;
        this.plateNumber = plateNumber;
    }
}
