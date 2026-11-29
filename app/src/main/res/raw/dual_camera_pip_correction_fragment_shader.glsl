#version 100
precision mediump float;
uniform sampler2D uTexSampler;
uniform vec2 uPipCenter;
uniform vec2 uPipHalfSize;
uniform vec2 uCropScale;
varying vec2 vTexSamplingCoord;

void main() {
  vec2 localPosition = (vTexSamplingCoord - uPipCenter) / uPipHalfSize;
  float squaredDistance = dot(localPosition, localPosition);
  vec2 correctedCoord = uPipCenter + (vTexSamplingCoord - uPipCenter) * uCropScale;
  float preserveBorder = smoothstep(0.8281, 0.9604, squaredDistance);
  float insidePip = 1.0 - step(1.0, squaredDistance);
  float correctionWeight = insidePip * (1.0 - preserveBorder);
  vec2 samplingCoord = mix(vTexSamplingCoord, correctedCoord, correctionWeight);
  gl_FragColor = texture2D(uTexSampler, samplingCoord);
}
