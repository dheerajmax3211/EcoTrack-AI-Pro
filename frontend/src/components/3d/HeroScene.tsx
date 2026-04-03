import { useRef } from 'react';
import { Canvas, useFrame } from '@react-three/fiber';
import { Float, MeshDistortMaterial, Sphere } from '@react-three/drei';
import { Vector3, Mesh } from 'three';

interface AnimatedSphereProps {
  position: Vector3 | [number, number, number];
  args: [number, number, number];
  color: string;
  speed: number;
  distort: number;
}

function AnimatedSphere({ position, args, color, speed, distort }: AnimatedSphereProps) {
  const meshRef = useRef<Mesh>(null);
  
  useFrame((state) => {
    if (meshRef.current) {
      meshRef.current.rotation.x = state.clock.getElapsedTime() * speed * 0.5;
      meshRef.current.rotation.y = state.clock.getElapsedTime() * speed * 0.3;
    }
  });

  return (
    <Float speed={2} rotationIntensity={0.5} floatIntensity={1}>
      <Sphere ref={meshRef} position={position} args={args}>
        <MeshDistortMaterial
          color={color}
          attach="material"
          distort={distort}
          speed={2}
          roughness={0.2}
          metalness={0.8}
        />
      </Sphere>
    </Float>
  );
}

export function HeroScene() {
  return (
    <div className="absolute inset-0 -z-10">
      <Canvas camera={{ position: [0, 0, 5], fov: 75 }}>
        <ambientLight intensity={0.5} />
        <pointLight position={[10, 10, 10]} intensity={1} />
        <pointLight position={[-10, -10, -10]} color="#22c55e" intensity={0.5} />
        
        <AnimatedSphere position={[-2, 1, -2]} args={[1, 64, 64]} color="#22c55e" speed={0.3} distort={0.4} />
        <AnimatedSphere position={[2, -1, -1]} args={[0.8, 64, 64]} color="#0ea5e9" speed={0.4} distort={0.3} />
        <AnimatedSphere position={[0, 2, -3]} args={[0.6, 64, 64]} color="#8b5cf6" speed={0.5} distort={0.5} />
        <AnimatedSphere position={[-1, -2, -2]} args={[0.5, 64, 64]} color="#f59e0b" speed={0.35} distort={0.35} />
        <AnimatedSphere position={[1.5, 0.5, -1.5]} args={[0.7, 64, 64]} color="#ec4899" speed={0.45} distort={0.45} />
        
        <mesh rotation-x={-Math.PI / 2} position={[0, -3, -2]}>
          <planeGeometry args={[20, 20]} />
          <meshStandardMaterial color="#0f172a" transparent opacity={0.5} />
        </mesh>
      </Canvas>
    </div>
  );
}
