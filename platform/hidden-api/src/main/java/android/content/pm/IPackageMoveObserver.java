package android.content.pm;

/**
 * Create by Baimsg on 2024/5/13
 **/
interface IPackageMoveObserver {
    void packageMoved(String packageName, int returnCode);
}

