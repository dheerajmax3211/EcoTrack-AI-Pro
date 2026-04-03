import { useEffect, useRef } from 'react'
import { motion, useSpring, useMotionValue } from 'framer-motion'

export function MagneticCursor() {
  const cursorX = useMotionValue(0)
  const cursorY = useMotionValue(0)
  const springX = useSpring(cursorX, { stiffness: 150, damping: 15, mass: 0.5 })
  const springY = useSpring(cursorY, { stiffness: 150, damping: 15, mass: 0.5 })
  const trailX = useSpring(cursorX, { stiffness: 50, damping: 20, mass: 1 })
  const trailY = useSpring(cursorY, { stiffness: 50, damping: 20, mass: 1 })

  useEffect(() => {
    const moveCursor = (e: MouseEvent) => {
      cursorX.set(e.clientX)
      cursorY.set(e.clientY)
    }
    window.addEventListener('mousemove', moveCursor)
    return () => window.removeEventListener('mousemove', moveCursor)
  }, [cursorX, cursorY])

  return (
    <>
      {/* Trail effect */}
      <motion.div
        className="fixed top-0 left-0 pointer-events-none z-[9998] mix-blend-difference hidden md:block"
        style={{ x: trailX, y: trailY, translateX: '-50%', translateY: '-50%' }}
      >
        <motion.div
          className="rounded-full bg-emerald-400/30"
          animate={{ width: 8, height: 8, opacity: 0.5 }}
        />
      </motion.div>

      {/* Main cursor */}
      <motion.div
        className="fixed top-0 left-0 pointer-events-none z-[9999] mix-blend-difference hidden md:block"
        style={{ x: springX, y: springY, translateX: '-50%', translateY: '-50%' }}
      >
        <motion.div className="rounded-full bg-emerald-400" style={{ width: 12, height: 12 }} />
      </motion.div>
    </>
  )
}
