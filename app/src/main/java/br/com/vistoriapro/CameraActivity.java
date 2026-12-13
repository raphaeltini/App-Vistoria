package br.com.vistoriapro;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.camera.core.*;
import androidx.camera.core.resolutionselector.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import java.io.File;

public class CameraActivity extends ComponentActivity {
 PreviewView view; ImageCapture capture; Camera camera; ProcessCameraProvider provider;
 Button shutter,flash; TextView info; boolean free, busy=false, torch=false;
 String target; int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 @Override public void onCreate(Bundle b){super.onCreate(b);target=getIntent().getStringExtra("path");free=getIntent().getBooleanExtra("free",false);
 if(target==null){finish();return;}LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(0xff142638);root.setPadding(dp(12),dp(12),dp(12),dp(12));
 TextView title=new TextView(this);title.setText("VISTORIA PRO  •  CÂMERA");title.setTextSize(20);title.setTextColor(Color.WHITE);root.addView(title);
 info=new TextView(this);info.setTextColor(Color.WHITE);info.setTextSize(14);info.setPadding(0,dp(12),0,dp(12));info.setText(free?"Modo livre — imagem inteira":"Enquadre a área na moldura 4:3 do laudo");root.addView(info);
 FrameLayout area=new FrameLayout(this);root.addView(area,new LinearLayout.LayoutParams(-1,0,1));
 FrameLayout frame=new FrameLayout(this);FrameLayout.LayoutParams fp=new FrameLayout.LayoutParams(-1,dp(250),Gravity.CENTER);area.addView(frame,fp);
 view=new PreviewView(this);view.setImplementationMode(PreviewView.ImplementationMode.COMPATIBLE);view.setScaleType(free?PreviewView.ScaleType.FIT_CENTER:PreviewView.ScaleType.FILL_CENTER);frame.addView(view,new FrameLayout.LayoutParams(-1,-1));
 if(!free){View grid=new View(this){android.graphics.Paint p=new android.graphics.Paint(3);protected void onDraw(android.graphics.Canvas c){p.setColor(0x88ffffff);p.setStrokeWidth(dp(1));for(int j=1;j<=2;j++){c.drawLine(getWidth()*j/3f,0,getWidth()*j/3f,getHeight(),p);c.drawLine(0,getHeight()*j/3f,getWidth(),getHeight()*j/3f,p);}p.setColor(0xff359acf);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(3));c.drawRect(1,1,getWidth()-1,getHeight()-1,p);p.setStyle(android.graphics.Paint.Style.FILL);}};frame.addView(grid,new FrameLayout.LayoutParams(-1,-1));}
 area.addOnLayoutChangeListener((v,l,t,r,bt,ol,ot,or,ob)->{int w=area.getWidth(),h=area.getHeight();if(w==0||h==0)return;int fw=free?w:Math.min(w,h*4/3),fh=free?h:fw*3/4;FrameLayout.LayoutParams p=(FrameLayout.LayoutParams)frame.getLayoutParams();if(p.width!=fw||p.height!=fh){p.width=fw;p.height=fh;frame.setLayoutParams(p);}});
 LinearLayout bar=new LinearLayout(this);Button cancel=new Button(this);cancel.setText("Voltar");cancel.setOnClickListener(v->finish());bar.addView(cancel,new LinearLayout.LayoutParams(0,-2,1));flash=new Button(this);flash.setText("Luz: off");flash.setEnabled(false);flash.setOnClickListener(v->{if(camera!=null){torch=!torch;camera.getCameraControl().enableTorch(torch);flash.setText(torch?"Luz: on":"Luz: off");}});bar.addView(flash,new LinearLayout.LayoutParams(0,-2,1));root.addView(bar);
 shutter=new Button(this);shutter.setText("●  CAPTURAR FOTO");shutter.setTextSize(18);shutter.setEnabled(false);shutter.setOnClickListener(v->take());root.addView(shutter,new LinearLayout.LayoutParams(-1,dp(62)));setContentView(root);
 view.setOnTouchListener(new View.OnTouchListener(){ScaleGestureDetector scale=new ScaleGestureDetector(CameraActivity.this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){public boolean onScale(ScaleGestureDetector d){if(camera!=null&&camera.getCameraInfo().getZoomState().getValue()!=null){ZoomState z=camera.getCameraInfo().getZoomState().getValue();camera.getCameraControl().setZoomRatio(Math.max(z.getMinZoomRatio(),Math.min(z.getMaxZoomRatio(),z.getZoomRatio()*d.getScaleFactor())));}return true;}});boolean multi;public boolean onTouch(View v,android.view.MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN)multi=false;if(e.getPointerCount()>1)multi=true;scale.onTouchEvent(e);if(e.getActionMasked()==MotionEvent.ACTION_UP&&!multi&&camera!=null){MeteringPoint p=view.getMeteringPointFactory().createPoint(e.getX(),e.getY());camera.getCameraControl().startFocusAndMetering(new FocusMeteringAction.Builder(p).build());}return true;}});
 if(ContextCompat.checkSelfPermission(this,Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)start();else requestPermissions(new String[]{Manifest.permission.CAMERA},90);}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==90&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)start();else if(r==90){Toast.makeText(this,"Autorize a câmera para fotografar.",Toast.LENGTH_LONG).show();finish();}}
 void start(){ListenableFuture<ProcessCameraProvider> future=ProcessCameraProvider.getInstance(this);future.addListener(()->{try{provider=future.get();ResolutionSelector selector=new ResolutionSelector.Builder().setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY).build();int rotation=getWindowManager().getDefaultDisplay().getRotation();Preview preview=new Preview.Builder().setResolutionSelector(selector).setTargetRotation(rotation).build();capture=new ImageCapture.Builder().setResolutionSelector(selector).setTargetRotation(rotation).setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY).build();preview.setSurfaceProvider(view.getSurfaceProvider());provider.unbindAll();camera=provider.bindToLifecycle(this,CameraSelector.DEFAULT_BACK_CAMERA,preview,capture);shutter.setEnabled(true);flash.setEnabled(camera.getCameraInfo().hasFlashUnit());}catch(Exception e){info.setText("Câmera indisponível: "+e.getMessage());}},ContextCompat.getMainExecutor(this));}
 void take(){if(capture==null||busy)return;busy=true;shutter.setEnabled(false);File f=new File(target);capture.takePicture(new ImageCapture.OutputFileOptions.Builder(f).build(),ContextCompat.getMainExecutor(this),new ImageCapture.OnImageSavedCallback(){public void onImageSaved(ImageCapture.OutputFileResults r){Intent result=new Intent();result.putExtra("free",free);setResult(RESULT_OK,result);finish();}public void onError(ImageCaptureException e){busy=false;shutter.setEnabled(true);info.setText("Falha ao capturar: "+e.getMessage());}});}
}
