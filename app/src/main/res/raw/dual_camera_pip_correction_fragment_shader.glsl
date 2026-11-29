#version 100
precision mediump float;
uniform sampler2D uTexSampler;
uniform vec2 uPipCenter;
uniform vec2 uPipHalfSize;
uniform vec2 uCropScale;
varying vec2 vTexSamplingCoord;

void main() {
  vec2 localPosition = (vTexSamplingCoord - uPipCenter) / uPipHalfSize;
  float distanceFromCenter = length(localPosition);
  vec2 correctedCoord = uPipCenter + (vTexSamplingCoord - uPipCenter) * uCropScale;
  vec4 original = texture2D(uTexSampler, vTexSamplingCoord);
  vec4 corrected = texture2D(uTexSampler, correctedCoord);
  float preserveBorder = smoothstep(0.91, 0.98, distanceFromCenter);
  float insidePip = 1.0 - step(1.0, distanceFromCenter);
  gl_FragColor = mix(original, mix(corrected, original, preserveBorder), insidePip);
}
