-- =============================================================================
-- AITRICS Vital Signs Monitoring System - Database Schema
-- Version: 1.0.0
--
-- 이 스크립트는 활력징후 모니터링 시스템의 데이터베이스 스키마를 정의합니다.
-- 모든 테이블은 낙관적 잠금(Optimistic Locking)을 위한 version 컬럼을 포함합니다.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 환자 정보 테이블 (patients)
--
-- 환자의 기본 정보를 저장합니다.
-- patient_id: 병원 내 환자 식별자 (예: P001, P002)
-- -----------------------------------------------------------------------------
CREATE TABLE patients (
    patient_id  VARCHAR(20) PRIMARY KEY,           -- 환자 식별자 (PK)
    name        VARCHAR(100) NOT NULL,             -- 환자 이름
    gender      VARCHAR(1) NOT NULL                -- 성별 (M: 남성, F: 여성)
                CHECK (gender IN ('M', 'F')),
    birth_date  DATE NOT NULL,                     -- 생년월일
    version     BIGINT NOT NULL DEFAULT 0,         -- 낙관적 잠금 버전
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,  -- 생성 시각
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP   -- 수정 시각
);

COMMENT ON TABLE patients IS '환자 기본 정보 테이블';
COMMENT ON COLUMN patients.patient_id IS '환자 고유 식별자';
COMMENT ON COLUMN patients.name IS '환자 이름';
COMMENT ON COLUMN patients.gender IS '성별 (M: 남성, F: 여성)';
COMMENT ON COLUMN patients.birth_date IS '생년월일';
COMMENT ON COLUMN patients.version IS '낙관적 잠금을 위한 버전 번호';
COMMENT ON COLUMN patients.created_at IS '레코드 생성 시각';
COMMENT ON COLUMN patients.updated_at IS '레코드 최종 수정 시각';

-- -----------------------------------------------------------------------------
-- 활력징후 테이블 (vitals)
--
-- 환자의 활력징후 측정 데이터를 저장합니다.
-- 복합 기본키: (patient_id, recorded_at, vital_type)
--
-- vital_type 설명:
--   HR   : Heart Rate (심박수, bpm)
--   RR   : Respiratory Rate (호흡수, breaths/min)
--   SBP  : Systolic Blood Pressure (수축기 혈압, mmHg)
--   DBP  : Diastolic Blood Pressure (이완기 혈압, mmHg)
--   SpO2 : Oxygen Saturation (산소포화도, %)
--   BT   : Body Temperature (체온, °C)
-- -----------------------------------------------------------------------------
CREATE TABLE vitals (
    patient_id   VARCHAR(20) NOT NULL,             -- 환자 식별자 (FK)
    recorded_at  TIMESTAMP NOT NULL,               -- 측정 시각
    vital_type   VARCHAR(10) NOT NULL              -- 활력징후 유형
                 CHECK (vital_type IN ('HR', 'RR', 'SBP', 'DBP', 'SpO2', 'BT')),
    value        DECIMAL(10, 2) NOT NULL,          -- 측정값
    version      BIGINT NOT NULL DEFAULT 1,        -- 낙관적 잠금 버전
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,  -- 생성 시각
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,  -- 수정 시각

    -- 복합 기본키: 동일 환자, 동일 시각, 동일 유형의 측정은 하나만 존재
    PRIMARY KEY (patient_id, recorded_at, vital_type),

    -- 환자 테이블 참조 (외래키)
    FOREIGN KEY (patient_id) REFERENCES patients(patient_id)
        ON DELETE RESTRICT  -- 환자 삭제 시 활력징후 데이터가 있으면 삭제 차단
        ON UPDATE CASCADE   -- 환자 ID 변경 시 연쇄 업데이트
);

COMMENT ON TABLE vitals IS '환자 활력징후 측정 데이터 테이블';
COMMENT ON COLUMN vitals.patient_id IS '환자 식별자 (patients 테이블 참조)';
COMMENT ON COLUMN vitals.recorded_at IS '활력징후 측정 시각';
COMMENT ON COLUMN vitals.vital_type IS '활력징후 유형 (HR/RR/SBP/DBP/SpO2/BT)';
COMMENT ON COLUMN vitals.value IS '측정값';
COMMENT ON COLUMN vitals.version IS '낙관적 잠금을 위한 버전 번호';
COMMENT ON COLUMN vitals.created_at IS '레코드 생성 시각';
COMMENT ON COLUMN vitals.updated_at IS '레코드 최종 수정 시각';

-- -----------------------------------------------------------------------------
-- 인덱스 (조회 성능 최적화)
--
-- 주요 조회 패턴:
-- 1. 특정 환자의 최근 활력징후 조회 -> idx_vitals_patient_time
-- 2. 특정 환자의 특정 유형 활력징후 시계열 조회 -> idx_vitals_patient_type_time
-- -----------------------------------------------------------------------------

-- 환자별 시간순 조회 최적화 (최근 활력징후 조회)
CREATE INDEX idx_vitals_patient_time
    ON vitals(patient_id, recorded_at DESC);

-- 환자별 활력징후 유형별 시간순 조회 최적화 (시계열 분석)
CREATE INDEX idx_vitals_patient_type_time
    ON vitals(patient_id, vital_type, recorded_at DESC);

-- -----------------------------------------------------------------------------
-- 활력징후 정상 범위 참조 테이블 (향후 확장용)
--
-- 각 활력징후 유형별 정상 범위를 정의합니다.
-- Phase 5 위험도 추론에서 활용될 수 있습니다.
-- -----------------------------------------------------------------------------
CREATE TABLE vital_reference_ranges (
    vital_type   VARCHAR(10) PRIMARY KEY,          -- 활력징후 유형
    unit         VARCHAR(20) NOT NULL,             -- 측정 단위
    normal_min   DECIMAL(10, 2) NOT NULL,          -- 정상 범위 최소값
    normal_max   DECIMAL(10, 2) NOT NULL,          -- 정상 범위 최대값
    critical_min DECIMAL(10, 2),                   -- 위험 범위 최소값 (이하 시 위험)
    critical_max DECIMAL(10, 2),                   -- 위험 범위 최대값 (이상 시 위험)
    description  VARCHAR(200)                      -- 설명
);

COMMENT ON TABLE vital_reference_ranges IS '활력징후 정상 범위 참조 테이블';

-- 기본 참조값 삽입
INSERT INTO vital_reference_ranges (vital_type, unit, normal_min, normal_max, critical_min, critical_max, description) VALUES
    ('HR',   'bpm',          60,  100,  40,  150, 'Heart Rate (심박수)'),
    ('RR',   'breaths/min',  12,   20,   8,   30, 'Respiratory Rate (호흡수)'),
    ('SBP',  'mmHg',         90,  120,  70,  180, 'Systolic Blood Pressure (수축기 혈압)'),
    ('DBP',  'mmHg',         60,   80,  40,  120, 'Diastolic Blood Pressure (이완기 혈압)'),
    ('SpO2', '%',            95,  100,  90, NULL, 'Oxygen Saturation (산소포화도)'),
    ('BT',   '°C',         36.1, 37.2,  35,   40, 'Body Temperature (체온)');
