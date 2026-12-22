<template>
 <div
    class="medical-center"
    aria-hidden="true"
  >
    <!-- 배경 원형 장식 -->
    <div class="background-circle"></div>

    <!-- 왼쪽 흰색 알약 -->
    <div class="tablet"></div>

    <!-- 오른쪽 민트색 캡슐 -->
    <div class="capsule"></div>

    <!-- 메인 알약 캐릭터 -->
    <div class="mascot">

      <!-- 의료용 모자 -->
      <div class="medical-hat">
        <span class="medical-cross"></span>
      </div>

      <!-- 얼굴 -->
      <div class="face">

        <!-- 눈 -->
        <span class="eye eye-left"></span>
        <span class="eye eye-right"></span>

        <!-- 볼터치 -->
        <span class="cheek cheek-left"></span>
        <span class="cheek cheek-right"></span>

        <!-- 웃는 입 -->
        <span class="mouth"></span>

      </div>
    </div>

    <!-- 반짝이 장식 -->
    <span class="sparkle sparkle-left">✦</span>
    <span class="sparkle sparkle-right">✦</span>
  </div>
</template>

<style scoped>
/* =========================================
   01. 캐릭터 전체 영역
   ========================================= */
.medical-center {
  position: relative;

  width: 300px;
  height: 200px;

  flex-shrink: 0;

  pointer-events: none;
  user-select: none;
}
/* =========================================
   02. 배경 원형 장식
   ========================================= */

   .background-circle {
  position: absolute;

  top: 32px;
  left: -2px;

  width: 320px;
  height: 320px;

  border-radius: 50%;

  background: rgba(255, 255, 255, 0.2);

  box-shadow:
    0 0 0 32px rgba(255, 255, 255, 0.12);
}


/* =========================================
   03. 메인 알약 캐릭터
   ========================================= */
.mascot {
  position: absolute;

  top: 34px;
  left: 107px;

  width: 102px;
  height: 148px;

  border-radius: 60px;

  background: linear-gradient(
    180deg,
    #ffffff 0%,
    #ffffff 53%,
    #8c91ff 54%,
    #5351ed 60%,
    #4340cf 100%
  );

  box-shadow:
    inset -10px -5px 15px rgba(36, 37, 146, 0.21),
    inset 9px 3px 14px rgba(255, 255, 255, 0.6),
    8px 14px 16px rgba(57, 51, 156, 0.19);

  transform: rotate(12deg);
}
/* =========================================
   04. 의료용 모자
   ========================================= */

.medical-hat {
  position: absolute;

  top: -20px;
  left: 18px;

  display: grid;
  place-items: center;

  width: 66px;
  height: 39px;

  border-radius: 9px;

  background: linear-gradient(
    120deg,
    #979aff,
    #4948e9
  );

  box-shadow:
    0 4px 5px rgba(41, 44, 133, 0.16);

  transform: perspective(65px) rotateX(-23deg);
}


/* =========================================
   05. 모자 십자가
   ========================================= */

.medical-cross {
  position: relative;

  display: block;

  width: 18px;
  height: 18px;
}

.medical-cross::before,
.medical-cross::after {
  content: "";

  position: absolute;

  top: 50%;
  left: 50%;

  background: var(--white);

  transform: translate(-50%, -50%);
}

.medical-cross::before {
  width: 18px;
  height: 6px;
}

.medical-cross::after {
  width: 6px;
  height: 18px;
}


/* =========================================
   06. 얼굴
   ========================================= */

.face {
  position: absolute;
  inset: 0;
}


/* 눈 */

.eye {
  position: absolute;

  top: 44px;

  width: 8px;
  height: 12px;

  border-radius: 50%;

  background: #222b51;
}

.eye-left {
  left: 27px;
}

.eye-right {
  right: 29px;
}


/* 볼터치 */

.cheek {
  position: absolute;

  top: 55px;

  width: 11px;
  height: 11px;

  border-radius: 50%;

  background: #ffc3c5;

  filter: blur(2px);
}

.cheek-left {
  left: 17px;
}

.cheek-right {
  right: 18px;
}


/* 웃는 입 */

.mouth {
  position: absolute;

  top: 54px;
  left: 44px;

  width: 16px;
  height: 9px;

  border: 3px solid #222b51;
  border-top: 0;

  border-radius: 0 0 15px 15px;
}


/* =========================================
   07. 왼쪽 흰색 알약
   ========================================= */

.tablet {
  position: absolute;

  top: 114px;
  left: 32px;

  width: 49px;
  height: 49px;

  border-radius: 50%;

  background: linear-gradient(
    90deg,
    #ffffff 45%,
    #c2cdec 49%,
    #ffffff 54%,
    #f3f4ff 100%
  );

  box-shadow:
    7px 3px #abb8ed,
    12px 8px 14px rgba(66, 66, 179, 0.19);

  transform: rotate(40deg) scaleX(0.76);
}


/* =========================================
   08. 오른쪽 민트색 캡슐
   ========================================= */

.capsule {
  position: absolute;

  top: 45px;
  right: 0;

  width: 65px;
  height: 33px;

  border-radius: 20px;

  background: linear-gradient(
    90deg,
    #25c9ad 50%,
    #ffffff 50%
  );

  box-shadow:
    inset 0 -6px 9px rgba(51, 67, 164, 0.22),
    inset 0 4px 5px rgba(255, 255, 255, 0.67),
    0 10px 12px rgba(65, 71, 145, 0.13);

  transform: rotate(-39deg);
}


/* =========================================
   09. 반짝이는 별 장식
   ========================================= */

.sparkle {
  position: absolute;

  font-size: 32px;
  line-height: 1.55;
  font-weight: 500;
}

.sparkle-left {
  top: 22px;
  left: 49px;

  color: var(--white);
}

.sparkle-right {
  top: 112px;
  left: 240px;

  color: #8486fb;
}


/* =========================================
   10. 모바일
   ========================================= */

@media (max-width: 767px) {
  .background-circle {
    display: none;
  }
}
</style>