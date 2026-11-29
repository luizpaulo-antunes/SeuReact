package com.seureact.app.media.capture

import android.content.Context
import android.opengl.GLES20
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.seureact.app.R
import com.seureact.app.domain.model.DualCameraGeometry
import com.seureact.app.domain.model.DualCameraPipTransform
import java.io.IOException

@UnstableApi
internal class DualCameraPipCorrectionEffect(
    initialTransform: DualCameraPipTransform,
) : GlEffect {
    @Volatile
    private var transform = DualCameraGeometry.constrain(initialTransform)

    fun updateTransform(transform: DualCameraPipTransform) {
        this.transform = DualCameraGeometry.constrain(transform)
    }

    internal fun correction(outputWidth: Int, outputHeight: Int) =
        DualCameraGeometry.pipCorrection(transform, outputWidth, outputHeight)

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): GlShaderProgram =
        DualCameraPipCorrectionShaderProgram(context, useHdr, this)
}

@UnstableApi
private class DualCameraPipCorrectionShaderProgram(
    context: Context,
    useHdr: Boolean,
    private val effect: DualCameraPipCorrectionEffect,
) : BaseGlShaderProgram(useHdr, 1) {
    private val glProgram = try {
        GlProgram(
            context,
            R.raw.camera_mask_vertex_shader,
            R.raw.dual_camera_pip_correction_fragment_shader,
        )
    } catch (error: IOException) {
        throw VideoFrameProcessingException(error)
    } catch (error: GlUtil.GlException) {
        throw VideoFrameProcessingException(error)
    }
    private var outputWidth = 1
    private var outputHeight = 1

    init {
        val identity = GlUtil.create4x4IdentityMatrix()
        glProgram.setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), 4)
        glProgram.setFloatsUniform("uTransformationMatrix", identity)
        glProgram.setFloatsUniform("uTexTransformationMatrix", identity)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        outputWidth = inputWidth.coerceAtLeast(1)
        outputHeight = inputHeight.coerceAtLeast(1)
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            val correction = effect.correction(outputWidth, outputHeight)
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform(
                "uPipCenter",
                floatArrayOf(correction.textureCenterX, correction.textureCenterY),
            )
            glProgram.setFloatsUniform(
                "uPipHalfSize",
                floatArrayOf(correction.textureHalfWidth, correction.textureHalfHeight),
            )
            glProgram.setFloatsUniform(
                "uCropScale",
                floatArrayOf(correction.cropScaleX, correction.cropScaleY),
            )
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        } catch (error: GlUtil.GlException) {
            throw VideoFrameProcessingException(error, presentationTimeUs)
        }
    }
}
