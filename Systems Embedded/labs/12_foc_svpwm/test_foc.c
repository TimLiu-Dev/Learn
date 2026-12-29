/* Lab 12: voltage-mode FOC maths (inverse Park -> SVPWM -> spring/damper), host-tested. */
#include <assert.h>
#include <math.h>
#include <stdio.h>

#define TWO_PI 6.2831853f
#define SQRT3_2 0.8660254f

typedef struct { float a, b, c; } Duty;

static float clampf_sym(float v, float limit) {
    return v > limit ? limit : (v < -limit ? -limit : v);
}

/* Electrical angle: the rotor's magnets repeat pole_pairs times per mechanical turn. */
static float electrical_angle(float mech_rad, float pole_pairs, float offset_rad) {
    float e = fmodf(mech_rad * pole_pairs - offset_rad, TWO_PI);
    return e < 0.0f ? e + TWO_PI : e;
}

/* Vd is always 0 here: we only ask for torque-producing voltage Vq. */
static Duty foc_duty(float vq, float theta_e, float vbus) {
    float v_alpha = -vq * sinf(theta_e);
    float v_beta = vq * cosf(theta_e);
    float va = v_alpha;
    float vb = -0.5f * v_alpha + SQRT3_2 * v_beta;
    float vc = -0.5f * v_alpha - SQRT3_2 * v_beta;
    float mid = 0.5f * (fmaxf(va, fmaxf(vb, vc)) + fminf(va, fminf(vb, vc)));
    Duty d = { 0.5f + (va - mid) / vbus, 0.5f + (vb - mid) / vbus, 0.5f + (vc - mid) / vbus };
    return d;
}

/* MIT-style virtual spring + damper. The output is a voltage, not a measured torque. */
static float impedance_vq(float kp, float kd, float q_des, float q, float dq_des, float dq, float vff,
                          float v_limit) {
    return clampf_sym(kp * (q_des - q) + kd * (dq_des - dq) + vff, v_limit);
}

/* The sensor jumps from 2 pi to 0 once per turn. Add up the changes, so the angle never jumps. */
static float unwrap(float total, float previous, float now) {
    float change = now - previous;
    if (change > TWO_PI / 2.0f) change -= TWO_PI;
    if (change < -TWO_PI / 2.0f) change += TWO_PI;
    return total + change;
}

int main(void) {
    const float vbus = 12.0f;
    const float v_max = vbus / sqrtf(3.0f); /* SVPWM linear limit, 6.93 V on a 12 V bus */

    assert(fabsf(electrical_angle(TWO_PI / 12.0f, 7.0f, 0.0f) - TWO_PI * 7.0f / 12.0f) < 1e-3f);

    for (int deg = 0; deg < 360; ++deg) {
        float th = (float)deg * TWO_PI / 360.0f;
        Duty d = foc_duty(v_max, th, vbus);
        assert(d.a >= -1e-4f && d.a <= 1.0001f);
        assert(d.b >= -1e-4f && d.b <= 1.0001f);
        assert(d.c >= -1e-4f && d.c <= 1.0001f);
        /* Line-to-line voltage must survive the common-mode shift unchanged. */
        float vab = (d.a - d.b) * vbus;
        float expect = -v_max * sinf(th) - (0.5f * v_max * sinf(th) + SQRT3_2 * v_max * cosf(th));
        assert(fabsf(vab - expect) < 1e-2f);
    }

    /* Zero command = equal duties = no line-to-line voltage = no torque. */
    Duty idle = foc_duty(0.0f, 1.0f, vbus);
    assert(fabsf(idle.a - 0.5f) < 1e-6f && fabsf(idle.b - idle.c) < 1e-6f);

    /* Spring pushes back towards q_des, and the limit protects motor and driver. */
    assert(impedance_vq(2.0f, 0.1f, 0.0f, 0.5f, 0.0f, 0.0f, 0.0f, 2.55f) < 0.0f);
    assert(fabsf(impedance_vq(50.0f, 0.1f, 1.0f, 0.0f, 0.0f, 0.0f, 0.0f, 2.55f) - 2.55f) < 1e-6f);
    /* After a lost connection everything except Kd is 0: only the movement itself is braked. */
    assert(impedance_vq(0.0f, 0.1f, 0.0f, 5.0f, 0.0f, 0.0f, 0.0f, 2.55f) == 0.0f);
    assert(impedance_vq(0.0f, 0.1f, 0.0f, 5.0f, 0.0f, 3.0f, 0.0f, 2.55f) < 0.0f);

    /* Crossing the zero point is a small step in both directions, not a full turn. */
    assert(fabsf(unwrap(6.2f, 6.2f, 0.1f) - (0.1f + TWO_PI)) < 1e-4f);
    assert(fabsf(unwrap(0.1f, 0.1f, 6.2f) - (6.2f - TWO_PI)) < 1e-4f);
    assert(fabsf(unwrap(1.0f, 1.0f, 1.2f) - 1.2f) < 1e-6f);

    /* The align trick of Lesson 0038a: 3 pi / 2 gives V_alpha = v and V_beta = 0. */
    Duty align = foc_duty(1.0f, 0.75f * TWO_PI, vbus);
    assert(align.a > align.b && fabsf(align.b - align.c) < 1e-5f);

    printf("  [Lab 12] FOC inverse Park, SVPWM & impedance limit passed (Vmax=%.2f V).\n", (double)v_max);
    return 0;
}
