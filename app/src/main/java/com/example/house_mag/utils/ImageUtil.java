package com.example.house_mag.utils;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;

import java.io.File;

/**
 * 图片解码小工具。
 *
 * <p>优先用 {@link ImageDecoder}（API 28+ 系统自带）：它会按 EXIF 自动摆正方向，
 * 老照片用相册原图存下来时方向经常是歪的；解码失败再退回 {@link BitmapFactory}。</p>
 */
public final class ImageUtil {

    private ImageUtil() {
    }

    /**
     * 解码缩略图，{@code sampleSize} 与 BitmapFactory 的 inSampleSize 含义一致。
     */
    public static Bitmap decodeThumbnail(String path, int sampleSize) {
        try {
            ImageDecoder.Source source = ImageDecoder.createSource(new File(path));
            return ImageDecoder.decodeBitmap(source, (decoder, info, src) -> {
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                if (sampleSize > 1) {
                    decoder.setTargetSampleSize(sampleSize);
                }
            });
        } catch (Exception e) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = Math.max(1, sampleSize);
            return BitmapFactory.decodeFile(path, options);
        }
    }

    /**
     * 解码用于全屏预览的大图：长边不超过 {@code maxSide}，既够看清身份证小字，
     * 又不会因为一张 4000 万像素的原图把内存撑爆。
     */
    public static Bitmap decodeForPreview(String path, int maxSide) {
        try {
            ImageDecoder.Source source = ImageDecoder.createSource(new File(path));
            return ImageDecoder.decodeBitmap(source, (decoder, info, src) -> {
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                int width = info.getSize().getWidth();
                int height = info.getSize().getHeight();
                int longest = Math.max(width, height);
                if (longest > maxSide) {
                    float scale = (float) maxSide / longest;
                    decoder.setTargetSize(Math.max(1, Math.round(width * scale)),
                            Math.max(1, Math.round(height * scale)));
                }
            });
        } catch (Exception e) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 2;
            return BitmapFactory.decodeFile(path, options);
        }
    }
}
