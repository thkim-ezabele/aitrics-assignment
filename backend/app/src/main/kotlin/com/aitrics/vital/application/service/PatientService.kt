package com.aitrics.vital.application.service

import com.aitrics.vital.common.DomainError
import com.aitrics.vital.common.Result
import com.aitrics.vital.domain.model.Patient
import com.aitrics.vital.domain.repository.PatientRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

/**
 * Patient Application Service (환자 애플리케이션 서비스)
 *
 * 환자 관련 비즈니스 유스케이스를 처리하는 애플리케이션 서비스입니다.
 * 트랜잭션 경계를 관리하고, 도메인 객체를 조합하여 비즈니스 로직을 수행합니다.
 *
 * @property patientRepository 환자 저장소 (DI)
 */
@Service
@Transactional
class PatientService(
    private val patientRepository: PatientRepository
) {
    private val logger = LoggerFactory.getLogger(PatientService::class.java)

    /**
     * 새 환자를 등록합니다.
     *
     * @param command 환자 등록 커맨드
     * @return 등록된 환자 또는 에러
     */
    fun register(command: RegisterPatientCommand): Result<Patient> {
        logger.debug("Registering patient with id: {}", command.patientId)

        if (patientRepository.existsById(command.patientId)) {
            logger.warn("Patient already exists with id: {}", command.patientId)
            return Result.Failure(DomainError.Patient.AlreadyExists(command.patientId))
        }

        val patient = Patient(
            patientId = command.patientId,
            name = command.name,
            gender = command.gender,
            birthDate = command.birthDate
        )

        val savedPatient = patientRepository.save(patient)
        logger.info("Patient registered successfully: {}", savedPatient.patientId)

        return Result.Success(savedPatient)
    }

    /**
     * 환자 정보를 업데이트합니다.
     * 낙관적 잠금을 통해 동시성 충돌을 방지합니다.
     *
     * @param command 환자 업데이트 커맨드
     * @return 업데이트된 환자 또는 에러
     */
    fun update(command: UpdatePatientCommand): Result<Patient> {
        logger.debug("Updating patient with id: {}", command.patientId)

        val patient = patientRepository.findById(command.patientId)
            ?: run {
                logger.warn("Patient not found with id: {}", command.patientId)
                return Result.Failure(DomainError.Patient.NotFound(command.patientId))
            }

        if (patient.version != command.version) {
            logger.warn(
                "Version mismatch for patient {}: expected {}, actual {}",
                command.patientId, command.version, patient.version
            )
            return Result.Failure(
                DomainError.Concurrency.VersionMismatch(
                    entityType = "Patient",
                    entityId = command.patientId,
                    expectedVersion = command.version,
                    actualVersion = patient.version
                )
            )
        }

        patient.update(
            name = command.name,
            gender = command.gender,
            birthDate = command.birthDate
        )

        val savedPatient = patientRepository.save(patient)
        logger.info("Patient updated successfully: {}", savedPatient.patientId)

        return Result.Success(savedPatient)
    }

    /**
     * 환자 ID로 환자를 조회합니다.
     *
     * @param patientId 환자 고유 식별자
     * @return 환자 또는 NotFound 에러
     */
    @Transactional(readOnly = true)
    fun findById(patientId: String): Result<Patient> {
        logger.debug("Finding patient with id: {}", patientId)

        val patient = patientRepository.findById(patientId)
            ?: return Result.Failure(DomainError.Patient.NotFound(patientId))

        return Result.Success(patient)
    }
}

/**
 * 환자 등록 커맨드
 *
 * @property patientId 환자 고유 식별자
 * @property name 환자 이름
 * @property gender 환자 성별 (M: 남성, F: 여성)
 * @property birthDate 환자 생년월일
 */
data class RegisterPatientCommand(
    val patientId: String,
    val name: String,
    val gender: String,
    val birthDate: LocalDate
)

/**
 * 환자 업데이트 커맨드
 *
 * @property patientId 환자 고유 식별자
 * @property name 환자 이름
 * @property gender 환자 성별 (M: 남성, F: 여성)
 * @property birthDate 환자 생년월일
 * @property version 낙관적 잠금을 위한 버전 (충돌 검증용)
 */
data class UpdatePatientCommand(
    val patientId: String,
    val name: String,
    val gender: String,
    val birthDate: LocalDate,
    val version: Long
)
