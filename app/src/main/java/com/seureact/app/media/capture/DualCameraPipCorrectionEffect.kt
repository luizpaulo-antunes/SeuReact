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
import com.seureact.app.domain.model.DualCameraPipCorrection
import com.seureact.app.domain.model.DualCameraPipTransform
import java.io.IOException

@UnstableApi
internal class DualCameraPipCorrectionEffect(
    initialTransform: DualCameraPipTransform,
) : GlEffect {
    @Volatile
    private var correction = DualCameraGeometry.pipCorrection(initialTransform)

    fun updateTransform(transform: DualCameraPipTransform) {
        correction = DualCameraGeometry.pipCorrection(transform)
    }

    internal fun correction() = correction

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
    private val pipCenter = FloatArray(2)
    private val pipHalfSize = FloatArray(2)
    private val cropScale = FloatArray(2)
    private var lastCorrection: DualCameraPipCorrection? = null

    init {
        val identity = GlUtil.create4x4IdentityMatrix()
        glProgram.setBufferAttribute("aFramePosition", GlUtil.getNormalizedCoordinateBounds(), 4)
        glProgram.setFloatsUniform("uTransformationMatrix", identity)
        glProgram.setFloatsUniform("uTexTransformationMatrix", identity)
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            val correction = effect.correction()
            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            if (correction != lastCorrection) {
                pipCenter[0] = correction.textureCenterX
                pipCenter[1] = correction.textureCenterY
                pipHalfSize[0] = correction.textureHalfWidth
                pipHalfSize[1] = correction.textureHalfHeight
                cropScale[0] = correction.cropScaleX
                cropScale[1] = correction.cropScaleY
                glProgram.setFloatsUniform("uPipCenter", pipCenter)
                glProgram.setFloatsUniform("uPipHalfSize", pipHalfSize)
                glProgram.setFloatsUniform("uCropScale", cropScale)
                lastCorrection = correction
            }
            glProgram.bindAttributesAndUniforms()
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        } catch (error: GlUtil.GlException) {
            throw VideoFrameProcessingException(error, presentationTimeUs)
        }
    }
}
