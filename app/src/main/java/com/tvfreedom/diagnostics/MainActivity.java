package com.tvfreedom.diagnostics;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.wifi.WifiManager;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.net.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
  LinearLayout root, results; EditText ipField; TextView status;
  ExecutorService pool=Executors.newSingleThreadExecutor();
  int dp(float v){return (int)(v*getResources().getDisplayMetrics().density);}
  public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(0xff101522); getWindow().setNavigationBarColor(0xff101522); build();}
  TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(6),0,dp(6));return t;}
  void build(){
    ScrollView scroll=new ScrollView(this); root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(22),dp(28),dp(22),dp(24));root.setBackgroundColor(0xff101522);scroll.addView(root);setContentView(scroll);
    root.addView(text("TV FREEDOM",12,0xff8ea5ff)); TextView title=text("TV diagnostics",30,0xffffffff);root.addView(title);
    root.addView(text("Find your Android TV on the same Wi-Fi and check which official access methods are available.",15,0xffb6c0d2));
    status=text("●  Ready to scan",14,0xff73d6ae);status.setPadding(0,dp(18),0,dp(12));root.addView(status);
    Button auto=button("Scan local Wi-Fi network");root.addView(auto);auto.setOnClickListener(v->scanNetwork());
    root.addView(text("OR ENTER TV IP ADDRESS",12,0xff8ea5ff));
    ipField=new EditText(this);ipField.setSingleLine(true);ipField.setHint("Example: 192.168.1.25");ipField.setHintTextColor(0xff7d8798);ipField.setTextColor(-1);ipField.setInputType(InputType.TYPE_CLASS_TEXT);ipField.setPadding(dp(14),dp(12),dp(14),dp(12));ipField.setBackgroundColor(0xff202a3b);root.addView(ipField);
    Button manual=button("Check this TV");root.addView(manual);manual.setOnClickListener(v->{String ip=ipField.getText().toString().trim();if(!validIp(ip)){show("Enter a valid local IPv4 address.");return;} checkIp(ip);});
    root.addView(text("SCAN RESULTS",12,0xff8ea5ff));results=new LinearLayout(this);results.setOrientation(1);root.addView(results);
    root.addView(text("Safety note: this app only checks whether common Android debugging ports respond. It does not authenticate, exploit, bypass a lock, change firmware, or unlock restricted features. Wireless debugging must be enabled and approved on the TV itself.",13,0xff9da9bc));
  }
  Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(-1);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff536dfe));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(52));p.setMargins(0,dp(8),0,dp(14));b.setLayoutParams(p);return b;}
  boolean validIp(String s){try{InetAddress a=InetAddress.getByName(s);return a instanceof Inet4Address && !a.isLoopbackAddress() && !a.isAnyLocalAddress();}catch(Exception e){return false;}}
  void show(String s){results.removeAllViews();results.addView(text(s,14,0xffffffff));}
  void scanNetwork(){status.setText("●  Scanning local subnet…");show("Looking for responding Android debugging services. This can take up to a minute.");pool.execute(()->{
    try{WifiManager wm=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);int raw=wm.getConnectionInfo().getIpAddress();if(raw==0){runOnUiThread(()->{status.setText("●  Wi-Fi address unavailable");show("Connect your phone to the same Wi-Fi as the TV, then enter the TV IP manually.");});return;}
      String base=String.format(java.util.Locale.US,"%d.%d.%d.",(raw&255),(raw>>8)&255,(raw>>16)&255);java.util.List<String> found=new java.util.ArrayList<>();
      for(int i=1;i<255;i++){String host=base+i;if((raw&255)==i)continue;if(probe(host,5555)||probe(host,37000)||probe(host,37100))found.add(host);}
      runOnUiThread(()->{status.setText("●  Scan complete");if(found.isEmpty())show("No common ADB ports responded. This does not prove the TV is unsupported. Check the TV's IP in Network settings and try manual check.");else{show("Devices with a responding ADB-related port:");for(String h:found){TextView t=text("•  "+h+"   —   check details",15,0xffffffff);t.setOnClickListener(v->{ipField.setText(h);checkIp(h);});results.addView(t);}}});
    }catch(Exception e){runOnUiThread(()->{status.setText("●  Scan failed");show("Could not read the Wi-Fi network. Try manual IP check.");});}
  });}
  boolean probe(String host,int port){try(Socket s=new Socket()){s.connect(new InetSocketAddress(host,port),180);return true;}catch(Exception e){return false;}}
  void checkIp(String host){status.setText("●  Checking "+host);show("Checking common debugging endpoints…");pool.execute(()->{boolean a=probe(host,5555),b=probe(host,37000),c=probe(host,37100);runOnUiThread(()->{status.setText("●  Check complete");results.removeAllViews();results.addView(text("TV address: "+host,18,-1));results.addView(text("ADB TCP 5555: "+(a?"Responding":"No response"),15,a?0xff73d6ae:0xffb6c0d2));results.addView(text("Wireless debugging 37000: "+(b?"Responding":"No response"),15,b?0xff73d6ae:0xffb6c0d2));results.addView(text("Wireless debugging 37100: "+(c?"Responding":"No response"),15,c?0xff73d6ae:0xffb6c0d2));results.addView(text("Next: on the TV, open Settings → System → Developer options → Wireless debugging. If Developer options crashes or is unavailable, this app cannot force-enable it remotely. Use the TV manufacturer's supported support/update route.",14,0xffffffff));});});}
  protected void onDestroy(){super.onDestroy();pool.shutdownNow();}
}
