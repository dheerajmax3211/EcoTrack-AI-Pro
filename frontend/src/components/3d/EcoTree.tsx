import { useRef, useMemo } from 'react'
import { useFrame } from '@react-three/fiber'
import { Float, MeshDistortMaterial } from '@react-three/drei'
import * as THREE from 'three'

interface EcoTreeProps {
  wasteScore: number
  recyclingRatio: number
}

export function EcoTree({ wasteScore, recyclingRatio }: EcoTreeProps) {
  const treeRef = useRef<THREE.Group>(null)
  const trunkRef = useRef<THREE.Mesh>(null)
  const canopyRef = useRef<THREE.Mesh>(null)

  const scale = useMemo(() => {
    const base = 0.5
    const growth = Math.max(0.5, wasteScore / 100) * 2
    return base + growth
  }, [wasteScore])

  const canopyColor = useMemo(() => {
    if (recyclingRatio > 0.7) return '#10b981'
    if (recyclingRatio > 0.4) return '#84cc16'
    if (recyclingRatio > 0.2) return '#eab308'
    return '#d97706'
  }, [recyclingRatio])

  useFrame((state) => {
    if (treeRef.current) {
      treeRef.current.rotation.y = Math.sin(state.clock.elapsedTime * 0.3) * 0.1
    }
    if (canopyRef.current) {
      canopyRef.current.rotation.y = Math.sin(state.clock.elapsedTime * 0.5) * 0.05
    }
  })

  return (
    <Float speed={1.5} rotationIntensity={0.2} floatIntensity={0.3}>
      <group ref={treeRef} scale={[scale, scale, scale]}>
        <mesh ref={trunkRef} position={[0, -0.5, 0]}>
          <cylinderGeometry args={[0.15, 0.25, 1.5, 8]} />
          <meshStandardMaterial color="#8B4513" roughness={0.9} />
        </mesh>

        <mesh ref={canopyRef} position={[0, 0.8, 0]}>
          <sphereGeometry args={[0.8, 16, 16]} />
          <MeshDistortMaterial
            color={canopyColor}
            distort={0.3}
            speed={2}
            roughness={0.6}
          />
        </mesh>

        <mesh position={[0.4, 0.5, 0.3]}>
          <sphereGeometry args={[0.5, 12, 12]} />
          <MeshDistortMaterial
            color={canopyColor}
            distort={0.4}
            speed={1.5}
            roughness={0.7}
            transparent
            opacity={0.8}
          />
        </mesh>

        <mesh position={[-0.3, 0.6, -0.2]}>
          <sphereGeometry args={[0.45, 12, 12]} />
          <MeshDistortMaterial
            color={canopyColor}
            distort={0.35}
            speed={1.8}
            roughness={0.65}
            transparent
            opacity={0.85}
          />
        </mesh>

        {Array.from({ length: 12 }).map((_, i) => {
          const angle = (i / 12) * Math.PI * 2
          const radius = 0.6 + Math.random() * 0.4
          return (
            <mesh
              key={i}
              position={[
                Math.cos(angle) * radius,
                0.5 + Math.random() * 0.8,
                Math.sin(angle) * radius,
              ]}
            >
              <sphereGeometry args={[0.08, 6, 6]} />
              <meshStandardMaterial
                color={canopyColor}
                emissive={canopyColor}
                emissiveIntensity={0.2}
              />
            </mesh>
          )
        })}
      </group>
    </Float>
  )
}
