//package servlet;
//
//import java.math.BigInteger;
//import java.security.SecureRandom;
//import java.util.Objects;
//
///**
// * Minimal Paillier Cryptosystem (textbook) for educational use. Features: - Key
// * generation (n, g = n+1), lambda = lcm(p-1, q-1), mu - Encryption / Decryption
// * over Z_n - Homomorphic addition: Enc(m1) * Enc(m2) mod n^2 == Enc(m1 + m2) -
// * Scalar multiplication: Enc(m)^k mod n^2 == Enc(k * m)
// *
// * NOTE: This is textbook Paillier, not hardened for side-channel resistance.
// * Use strong key sizes (≥ 2048 bits) and consider blinding/constant-time ops
// * in production.
// */
//public class paillier {
//
//	public static final class PublicKey {
//		private final BigInteger n;
//		private final BigInteger n2;
//		private final BigInteger g;
//		private final int bitLength;
//
//		private PublicKey(BigInteger n, BigInteger g, int bitLength) {
//			this.n = n;
//			this.n2 = n.multiply(n);
//			this.g = g;
//			this.bitLength = bitLength;
//		}
//
//		public BigInteger getN() {
//			return n;
//		}
//
//		public BigInteger getN2() {
//			return n2;
//		}
//
//		public BigInteger getG() {
//			return g;
//		}
//
//		public int getBitLength() {
//			return bitLength;
//		}
//	}
//
//	public static final class PrivateKey {
//		private final BigInteger lambda;
//		private final BigInteger mu;
//
//		private PrivateKey(BigInteger lambda, BigInteger mu) {
//			this.lambda = lambda;
//			this.mu = mu;
//		}
//
//		public BigInteger getLambda() {
//			return lambda;
//		}
//
//		public BigInteger getMu() {
//			return mu;
//		}
//	}
//
//	public static final class KeyPair {
//		private final PublicKey pub;
//		private final PrivateKey prv;
//
//		public KeyPair(PublicKey pub, PrivateKey prv) {
//			this.pub = pub;
//			this.prv = prv;
//		}
//
//		public PublicKey getPublicKey() {
//			return pub;
//		}
//
//		public PrivateKey getPrivateKey() {
//			return prv;
//		}
//	}
//
//	private static final SecureRandom RNG = new SecureRandom();
//
//	public static KeyPair generateKeyPair(int modulusBits) {
//		if (modulusBits < 1024) {
//			throw new IllegalArgumentException("Use at least 1024 bits; 2048+ recommended.");
//		}
//
//		int primeBits = modulusBits / 2;
//		BigInteger p, q;
//		do {
//			p = BigInteger.probablePrime(primeBits, RNG);
//			do {
//				q = BigInteger.probablePrime(primeBits, RNG);
//			} while (p.equals(q));
//		} while (!p.gcd(q).equals(BigInteger.ONE)); // should hold for distinct primes
//
//		BigInteger n = p.multiply(q);
//		BigInteger p1 = p.subtract(BigInteger.ONE);
//		BigInteger q1 = q.subtract(BigInteger.ONE);
//		BigInteger lambda = lcm(p1, q1);
//
//		BigInteger g = n.add(BigInteger.ONE);
//		BigInteger n2 = n.multiply(n);
//
//		BigInteger u = g.modPow(lambda, n2);
//		BigInteger L = L(u, n);
//		BigInteger mu = L.modInverse(n);
//
//		PublicKey pub = new PublicKey(n, g, modulusBits);
//		PrivateKey prv = new PrivateKey(lambda, mu);
//		return new KeyPair(pub, prv);
//	}
//
//	public static BigInteger encrypt(BigInteger m, PublicKey pk) {
//		Objects.requireNonNull(m);
//		requireInRange(m, BigInteger.ZERO, pk.n.subtract(BigInteger.ONE), "plaintext m");
//		BigInteger n = pk.n;
//		BigInteger n2 = pk.n2;
//
//		BigInteger r;
//		do {
//			r = new BigInteger(n.bitLength(), RNG).mod(n);
//		} while (r.signum() <= 0 || !r.gcd(n).equals(BigInteger.ONE));
//
//		BigInteger gm = pk.g.modPow(m, n2);
//		BigInteger rn = r.modPow(n, n2);
//		return gm.multiply(rn).mod(n2);
//	}
//
//	public static BigInteger decrypt(BigInteger c, PublicKey pk, PrivateKey sk) {
//		Objects.requireNonNull(c);
//		BigInteger n = pk.n;
//		BigInteger n2 = pk.n2;
//
//		if (c.signum() <= 0 || c.compareTo(n2) >= 0) {
//			throw new IllegalArgumentException("ciphertext must be in [1, n^2-1]");
//		}
//
//		BigInteger u = c.modPow(sk.lambda, n2);
//		BigInteger L = L(u, n);
//		return L.multiply(sk.mu).mod(n);
//	}
//
//	public static BigInteger addCiphertexts(BigInteger c1, BigInteger c2, PublicKey pk) {
//		return c1.multiply(c2).mod(pk.n2);
//	}
//
//	public static BigInteger multiplyByScalar(BigInteger c, BigInteger k, PublicKey pk) {
//		return c.modPow(k, pk.n2);
//	}
//
//	private static BigInteger L(BigInteger u, BigInteger n) {
//		return u.subtract(BigInteger.ONE).divide(n);
//	}
//
//	private static BigInteger lcm(BigInteger a, BigInteger b) {
//		return a.divide(a.gcd(b)).multiply(b);
//	}
//
//	private static void requireInRange(BigInteger x, BigInteger lo, BigInteger hi, String name) {
//		if (x.compareTo(lo) < 0 || x.compareTo(hi) > 0) {
//			throw new IllegalArgumentException(name + " must be in [" + lo + ", " + hi + "]");
//		}
//	}
//
//	public static BigInteger encryptBytes(byte[] data, PublicKey pk) {
//		BigInteger m = new BigInteger(1, data);
//		if (m.compareTo(pk.n) >= 0) {
//			throw new IllegalArgumentException("Data too large for modulus; use chunking.");
//		}
//		return encrypt(m, pk);
//	}
//
//	public static byte[] decryptToBytes(BigInteger c, PublicKey pk, PrivateKey sk) {
//		BigInteger m = decrypt(c, pk, sk);
//		byte[] raw = m.toByteArray();
//
//		if (raw.length > 1 && raw[0] == 0) {
//			byte[] trimmed = new byte[raw.length - 1];
//			System.arraycopy(raw, 1, trimmed, 0, trimmed.length);
//			return trimmed;
//		}
//		return raw;
//	}
//
//	public static void main(String[] args) {
//
//		KeyPair kp = generateKeyPair(2048);
//		PublicKey pub = kp.getPublicKey();
//		PrivateKey prv = kp.getPrivateKey();
//
//		BigInteger m1 = new BigInteger("12345678901234567890");
//		BigInteger m2 = new BigInteger("98765432109876543210");
//
//		BigInteger c1 = encrypt(m1, pub);
//		BigInteger c2 = encrypt(m2, pub);
//
//		BigInteger cSum = addCiphertexts(c1, c2, pub);
//		BigInteger decSum = decrypt(cSum, pub, prv);
//
//		BigInteger cScaled = multiplyByScalar(c1, BigInteger.valueOf(7), pub);
//		BigInteger decScaled = decrypt(cScaled, pub, prv);
//
//		System.out.println("m1:       " + m1);
//		System.out.println("m2:       " + m2);
//		System.out.println("m1+m2:    " + m1.add(m2));
//		System.out.println("decSum:   " + decSum);
//		System.out.println("7*m1:     " + m1.multiply(BigInteger.valueOf(7)));
//		System.out.println("decScaled:" + decScaled);
//	}
//}



package servlet;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.Objects;

/**
 * Minimal Paillier Cryptosystem (textbook) for educational use.
 * Features:
 *  - Key generation (n, g = n+1), lambda = lcm(p-1, q-1), mu
 *  - Encryption / Decryption over Z_n
 *  - Homomorphic addition:   Enc(m1) * Enc(m2) mod n^2  == Enc(m1 + m2)
 *  - Scalar multiplication:  Enc(m)^k   mod n^2         == Enc(k * m)
 *
 * NOTE: This is textbook Paillier, not hardened for side-channel resistance.
 * Use strong key sizes (≥ 2048 bits) and consider blinding/constant-time ops in production.
 */
public class paillier {

    public static final class PublicKey {
        private final BigInteger n;     
        private final BigInteger n2;   
        private final BigInteger g;     
        private final int bitLength;

        private PublicKey(BigInteger n, BigInteger g, int bitLength) {
            this.n = n;
            this.n2 = n.multiply(n);
            this.g = g;
            this.bitLength = bitLength;
        }

        public BigInteger getN() { return n; }
        public BigInteger getN2() { return n2; }
        public BigInteger getG() { return g; }
        public int getBitLength() { return bitLength; }
    }

    public static final class PrivateKey {
        private final BigInteger lambda; 
        private final BigInteger mu;     

        private PrivateKey(BigInteger lambda, BigInteger mu) {
            this.lambda = lambda;
            this.mu = mu;
        }

        public BigInteger getLambda() { return lambda; }
        public BigInteger getMu() { return mu; }
    }

    public static final class KeyPair {
        private final PublicKey pub;
        private final PrivateKey prv;

        public KeyPair(PublicKey pub, PrivateKey prv) {
            this.pub = pub;
            this.prv = prv;
        }

        public PublicKey getPublicKey() { return pub; }
        public PrivateKey getPrivateKey() { return prv; }
    }

    private static final SecureRandom RNG = new SecureRandom();

   
    public static KeyPair generateKeyPair(int modulusBits) {
        if (modulusBits < 1024) {
            throw new IllegalArgumentException("Use at least 1024 bits; 2048+ recommended.");
        }

       
        int primeBits = modulusBits / 2;
        BigInteger p, q;
        do {
            p = BigInteger.probablePrime(primeBits, RNG);
            do {
                q = BigInteger.probablePrime(primeBits, RNG);
            } while (p.equals(q));
        } while (!p.gcd(q).equals(BigInteger.ONE)); // should hold for distinct primes

        BigInteger n = p.multiply(q);
        BigInteger p1 = p.subtract(BigInteger.ONE);
        BigInteger q1 = q.subtract(BigInteger.ONE);
        BigInteger lambda = lcm(p1, q1);

       
        BigInteger g = n.add(BigInteger.ONE);
        BigInteger n2 = n.multiply(n);

       
        BigInteger u = g.modPow(lambda, n2);
        BigInteger L = L(u, n);
        BigInteger mu = L.modInverse(n);

        PublicKey pub = new PublicKey(n, g, modulusBits);
        PrivateKey prv = new PrivateKey(lambda, mu);
        return new KeyPair(pub, prv);
    }

   
    public static BigInteger encrypt(BigInteger m, PublicKey pk) {
        Objects.requireNonNull(m);
        requireInRange(m, BigInteger.ZERO, pk.n.subtract(BigInteger.ONE), "plaintext m");
        BigInteger n = pk.n;
        BigInteger n2 = pk.n2;

        
        BigInteger r;
        do {
            r = new BigInteger(n.bitLength(), RNG).mod(n);
        } while (r.signum() <= 0 || !r.gcd(n).equals(BigInteger.ONE));

        
        BigInteger gm = pk.g.modPow(m, n2);
        BigInteger rn = r.modPow(n, n2);
        return gm.multiply(rn).mod(n2);
    }

   
    public static BigInteger decrypt(BigInteger c, PublicKey pk, PrivateKey sk) {
        Objects.requireNonNull(c);
        BigInteger n = pk.n;
        BigInteger n2 = pk.n2;

        if (c.signum() <= 0 || c.compareTo(n2) >= 0) {
            throw new IllegalArgumentException("ciphertext must be in [1, n^2-1]");
        }

        
        BigInteger u = c.modPow(sk.lambda, n2);
        BigInteger L = L(u, n);
        return L.multiply(sk.mu).mod(n);
    }

    
    public static BigInteger addCiphertexts(BigInteger c1, BigInteger c2, PublicKey pk) {
        return c1.multiply(c2).mod(pk.n2);
    }

    
    public static BigInteger multiplyByScalar(BigInteger c, BigInteger k, PublicKey pk) {
        return c.modPow(k, pk.n2);
    }

   
    private static BigInteger L(BigInteger u, BigInteger n) {
        return u.subtract(BigInteger.ONE).divide(n);
    }

   
    private static BigInteger lcm(BigInteger a, BigInteger b) {
        return a.divide(a.gcd(b)).multiply(b);
    }

    private static void requireInRange(BigInteger x, BigInteger lo, BigInteger hi, String name) {
        if (x.compareTo(lo) < 0 || x.compareTo(hi) > 0) {
            throw new IllegalArgumentException(name + " must be in [" + lo + ", " + hi + "]");
        }
    }

   

   
    public static BigInteger encryptBytes(byte[] data, PublicKey pk) {
        BigInteger m = new BigInteger(1, data);
        if (m.compareTo(pk.n) >= 0) {
            throw new IllegalArgumentException("Data too large for modulus; use chunking.");
        }
        return encrypt(m, pk);
    }

    
    public static byte[] decryptToBytes(BigInteger c, PublicKey pk, PrivateKey sk) {
        BigInteger m = decrypt(c, pk, sk);
        byte[] raw = m.toByteArray();
       
        if (raw.length > 1 && raw[0] == 0) {
            byte[] trimmed = new byte[raw.length - 1];
            System.arraycopy(raw, 1, trimmed, 0, trimmed.length);
            return trimmed;
        }
        return raw;
    }

   
    public static void main(String[] args) {
        
        KeyPair kp = generateKeyPair(2048);
        PublicKey pub = kp.getPublicKey();
        PrivateKey prv = kp.getPrivateKey();

        BigInteger m1 = new BigInteger("12345678901234567890");
        BigInteger m2 = new BigInteger("98765432109876543210");

        BigInteger c1 = encrypt(m1, pub);
        BigInteger c2 = encrypt(m2, pub);

        
        BigInteger cSum = addCiphertexts(c1, c2, pub);
        BigInteger decSum = decrypt(cSum, pub, prv);

       
        BigInteger cScaled = multiplyByScalar(c1, BigInteger.valueOf(7), pub);
        BigInteger decScaled = decrypt(cScaled, pub, prv);

        System.out.println("m1:       " + m1);
        System.out.println("m2:       " + m2);
        System.out.println("m1+m2:    " + m1.add(m2));
        System.out.println("decSum:   " + decSum);
        System.out.println("7*m1:     " + m1.multiply(BigInteger.valueOf(7)));
        System.out.println("decScaled:" + decScaled);
    }
}
