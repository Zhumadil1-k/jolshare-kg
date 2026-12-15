package kg.bishkek.jolshare.repository;

import kg.bishkek.jolshare.domain.CommuterProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CommuterProfileRepository extends JpaRepository<CommuterProfile, Long> {
    Optional<CommuterProfile> findByPhoneNumber(String phoneNumber);

    boolean existsByPhoneNumber(String phoneNumber);

    boolean existsByIdPassportFingerprint(String idPassportFingerprint);

    boolean existsByDriverLicenseFingerprint(String driverLicenseFingerprint);
}
