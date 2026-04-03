import { Canvas } from '@react-three/fiber'
import { Environment, OrbitControls } from '@react-three/drei'
import { EcoTree } from './EcoTree'

interface SceneProps {
  wasteScore: number
  recyclingRatio: number
}

export function Scene({ wasteScore, recyclingRatio }: SceneProps) {
  return (
    <Canvas
      camera={{ position: [0, 2, 5], fov: 50 }}
      className="w-full h-full"
    >
      <ambientLight intensity={0.4} />
      <directionalLight position={[5, 5, 5]} intensity={1} />
      <pointLight position={[-5, 3, -5]} intensity={0.5} color="#22c55e" />
      <EcoTree wasteScore={wasteScore} recyclingRatio={recyclingRatio} />
      <Environment preset="forest" />
      <OrbitControls
        enableZoom={false}
        enablePan={false}
        autoRotate
        autoRotateSpeed={0.5}
        maxPolarAngle={Math.PI / 2}
        minPolarAngle={Math.PI / 4}
      />
    </Canvas>
  )
}
