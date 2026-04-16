package util;

import java.io.*;
import java.net.Socket;

public class FileTransferManager {
    private static final int BUFFER_SIZE = 4096;

    public static void sendFile(Socket socket, File file) throws IOException {
        try (
            DataOutputStream dos = new DataOutputStream(socket.getOutputStream());
            FileInputStream fis = new FileInputStream(file)
        ) {
            dos.writeUTF(file.getName());
            dos.writeLong(file.length());

            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                dos.write(buffer, 0, bytesRead);
            }
            dos.flush();
        }
    }

    public static void receiveFile(Socket socket, String savePath) throws IOException {
        try (
            DataInputStream dis = new DataInputStream(socket.getInputStream())
        ) {
            String fileName = dis.readUTF();
            long fileSize = dis.readLong();
            File destFile = new File(savePath, fileName);

            try (FileOutputStream fos = new FileOutputStream(destFile)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int bytesRead;
                long totalRead = 0;
                while (totalRead < fileSize && (bytesRead = dis.read(buffer, 0, (int) Math.min(buffer.length, fileSize - totalRead))) != -1) {
                    fos.write(buffer, 0, bytesRead);
                    totalRead += bytesRead;
                }
            }
        }
    }
}
