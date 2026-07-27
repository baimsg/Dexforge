package android.content;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.IInterface;

/**
 * Create by Baimsg on 2024/5/7
 **/
public interface IIntentReceiver extends IInterface {

    void performReceive(Intent intent, int resultCode, String data, Bundle extras, boolean ordered,
                        boolean sticky, int sendingUser);

    abstract class Stub extends Binder implements IIntentReceiver {
        public static IIntentReceiver asInterface(android.os.IBinder obj) {
            throw new UnsupportedOperationException();
        }

        @Override
        public IBinder asBinder() {
            return this;
        }
    }
}