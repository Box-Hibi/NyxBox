package io.github.boxhibi.nyxbox;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** Only one generated JSON per URI. No paths from outside the private share directory. */
public final class ShareFile extends ContentProvider {
    @Override public boolean onCreate(){return true;}
    private File resolve(Uri uri){
        String name=uri.getLastPathSegment();
        if(name==null||!name.matches("NyxBox-[0-9]+[.]json")||uri.getPathSegments().size()!=1)throw new IllegalArgumentException();
        return new File(new File(getContext().getCacheDir(),"shared"),name);
    }
    @Override public String getType(Uri uri){return "application/json";}
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException();
        return ParcelFileDescriptor.open(resolve(uri),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri uri,String[] columns,String selection,String[] args,String order){
        File f=resolve(uri);if(columns==null)columns=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor cursor=new MatrixCursor(columns);
        var row=cursor.newRow();for(String key:columns){
            if(OpenableColumns.DISPLAY_NAME.equals(key))row.add(f.getName());
            else if(OpenableColumns.SIZE.equals(key))row.add(f.length());else row.add(null);
        }return cursor;
    }
    @Override public int delete(Uri uri,String a,String[] b){throw new UnsupportedOperationException();}
    @Override public int update(Uri uri,ContentValues c,String a,String[] b){throw new UnsupportedOperationException();}
    @Override public Uri insert(Uri uri,ContentValues c){throw new UnsupportedOperationException();}
}
