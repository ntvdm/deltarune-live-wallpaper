package com.ntvdm.drbbg;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Shader;
import android.os.Handler;
import android.os.Looper;
import android.service.wallpaper.WallpaperService;
import android.util.Log;
import android.view.SurfaceHolder;

public class BattleBgWallpaperService extends WallpaperService {

    @Override
    public Engine onCreateEngine() {
        return new BattleBgEngine();
    }

    private class BattleBgEngine extends Engine {

        // real reason to run it slower than the display can show
        private static final long FRAME_DELAY_MS = 33; // about 30fps
        private static final float TILE_SIZE = 73f;
        private static final float BOTTOM_SPEED_X = TILE_SIZE / 4.0f;  // possible settings modifier?
        private static final float BOTTOM_SPEED_Y = TILE_SIZE / 4.0f;
        private static final float TOP_SPEED_X = -TILE_SIZE / 1.0f;
        private static final float TOP_SPEED_Y = -TILE_SIZE / 1.0f;

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Paint topPaint = new Paint();
        private final Paint bottomPaint = new Paint();
        private final Matrix topMatrix = new Matrix();
        private final Matrix bottomMatrix = new Matrix();

        private Bitmap topBitmap;
        private Bitmap bottomBitmap;

        private boolean visible = false;
        private long startTime;

        private final Runnable drawRunner = new Runnable() {
            @Override
            public void run() {
                drawFrame();
            }
        };

        @Override
        public void onCreate(SurfaceHolder surfaceHolder) {
            super.onCreate(surfaceHolder);
            loadLayers();
            startTime = System.currentTimeMillis();
        }

        private void loadLayers() {
            topBitmap = loadDrawable(R.drawable.bg_top, "bg_top");
            bottomBitmap = loadDrawable(R.drawable.bg_bottom, "bg_bottom");

            if (topBitmap != null) {
                BitmapShader shader = new BitmapShader(topBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
                topPaint.setShader(shader);
                topPaint.setAntiAlias(false);
            }

            if (bottomBitmap != null) {
                BitmapShader shader = new BitmapShader(bottomBitmap, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
                bottomPaint.setShader(shader);
                bottomPaint.setAntiAlias(false);
            }
        }

        private Bitmap loadDrawable(int resId, String debugName) {
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inScaled = false;
            Bitmap bitmap = BitmapFactory.decodeResource(getResources(), resId, options);
            return bitmap;
        }

        @Override
        public void onVisibilityChanged(boolean visible) {
            this.visible = visible;
            handler.removeCallbacks(drawRunner);
            if (visible)
                handler.post(drawRunner);
        }

        @Override
        public void onDestroy() {
            handler.removeCallbacks(drawRunner);
            if (topBitmap != null)
                topBitmap.recycle();
            if (bottomBitmap != null)
                bottomBitmap.recycle();
            super.onDestroy();
        }

        private void drawFrame() {
            SurfaceHolder holder = getSurfaceHolder();
            Canvas canvas = null;

            try {
                canvas = holder.lockCanvas();
                if (canvas != null)
                    renderBackground(canvas);
            } finally {
                if (canvas != null)
                    holder.unlockCanvasAndPost(canvas);
            }

            handler.removeCallbacks(drawRunner);
            if (visible)
                handler.postDelayed(drawRunner, FRAME_DELAY_MS);
        }

        private void renderBackground(Canvas canvas) {
            canvas.drawColor(Color.BLACK);

            float elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000f;

            if (bottomBitmap != null && bottomPaint.getShader() != null) {
                bottomMatrix.setTranslate(
                        wrap(elapsedSeconds * BOTTOM_SPEED_X, bottomBitmap.getWidth()),
                        wrap(elapsedSeconds * BOTTOM_SPEED_Y, bottomBitmap.getHeight()));
                bottomPaint.getShader().setLocalMatrix(bottomMatrix);
                canvas.drawRect(0, 0, canvas.getWidth(), canvas.getHeight(), bottomPaint);
            }

            if (topBitmap != null && topPaint.getShader() != null) {
                topMatrix.setTranslate(
                        wrap(elapsedSeconds * TOP_SPEED_X, topBitmap.getWidth()),
                        wrap(elapsedSeconds * TOP_SPEED_Y, topBitmap.getHeight()));
                topPaint.getShader().setLocalMatrix(topMatrix);
                canvas.drawRect(0, 0, canvas.getWidth(), canvas.getHeight(), topPaint);
            }
        }

        private float wrap(float value, int tileSize) {
            if (tileSize <= 0)
                return 0;
            float m = value % tileSize;
            return m < 0 ? m + tileSize : m;
        }
    }
}